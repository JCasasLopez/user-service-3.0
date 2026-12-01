package dev.jcasaslopez.user.controller;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.PasswordResetRequestDto;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class ResetPasswordIntegrationTest extends BaseIntegrationTest {

	@Autowired private PasswordEncoder passwordEncoder;
	@Value("${frontend.url}") private String frontEndUrl;
	@Value("${frontend.paths.password-reset}") private String passwordResetPath;
	@Value("${frontend.paths.account-confirmation}") private String accountConfirmationPath;
	@Value("${kafka.topic.name.notifications}") private String topicName;
	private KafkaConsumer<String, NotificationEvent> consumer;
	private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");
	private static final String PASSWORD = "D0eP@ssw0rd123";
	private static final String EMAIL = "joe.doe@example.com";

	@BeforeEach
	void setUp() {
		consumer = KafkaTestHelper.createNotificationConsumer(kafkaContainer.getBootstrapServers(), topicName);
	}

	@AfterEach
	void tearDown() {
		consumer.close();
	}

	@Test
	void reset_password_endpoint_happy_path() {
		// Arrange
		User confirmedUser = persistConfirmedUser();

		// Act
		RestTestClient.ResponseSpec response = sendPasswordResetRequest(new PasswordResetRequestDto(confirmedUser.getEmail()));

		// Assert
		response.expectStatus().isAccepted();
		assertTokenIsPersisted(confirmedUser, TokenPurpose.PASSWORD_RESET);
		assertEmailWithLinkIsSent(NotificationType.FORGOT_PASSWORD, passwordResetPath);
	}
	
	@Test
	void reset_password_if_user_not_found_returns_202_and_does_nothing_else() {
		// Arrange
		// This time the user is NOT persisted.
		
		// Act
		RestTestClient.ResponseSpec response = sendPasswordResetRequest(new PasswordResetRequestDto(EMAIL));

		// Assert
		response.expectStatus().isAccepted();
		
		// No observable effects in either the token or the outbox repositories, or in the Kafka topic.
		assertAll(
				() -> assertEquals(0, tokenRepository.count()),
				() -> assertEquals(0, outboxRepository.count()),
				() -> assertTrue(KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2)).isEmpty())
		);
	}
	
	@Test
	void reset_password_if_account_is_pending_confirmation_resends_account_confirmation() {
		// Arrange
		User pendingUser = persistPendingUser();
		
		// Act
		RestTestClient.ResponseSpec response = sendPasswordResetRequest(new PasswordResetRequestDto(EMAIL));

		// Assert
		response.expectStatus().isAccepted();
		assertTokenIsPersisted(pendingUser, TokenPurpose.ACCOUNT_CONFIRMATION);
		assertEmailWithLinkIsSent(NotificationType.VERIFY_EMAIL, accountConfirmationPath);
	}
	
	@Test
	void reset_password_revokes_previous_token_when_requested_again() {
		// Arrange
		User confirmedUser = persistConfirmedUser();
		sendPasswordResetRequest(new PasswordResetRequestDto(EMAIL));

		// Act
		RestTestClient.ResponseSpec response = sendPasswordResetRequest(new PasswordResetRequestDto(EMAIL));

		// Assert
		response.expectStatus().isAccepted();
		List<Token> tokens = tokenRepository.findAllByUser(confirmedUser);

		assertAll(
				// Both tokens are for password reset
				() -> assertEquals(2, tokens.size()),
				() -> assertTrue(tokens.stream().allMatch(token -> token.getPurpose() == TokenPurpose.PASSWORD_RESET)),

				// The first token is revoked, only the new one remains active
				() -> assertEquals(1, tokens.stream().filter(token -> token.getUsedAt() == null).count())
		);
	}

	// Helpers

	private RestTestClient.ResponseSpec sendPasswordResetRequest(PasswordResetRequestDto request) {
		return restTestClient.post()
				.uri(Endpoints.PASSWORD_RESET_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}

	private User newUser() {
		return new User("joe.doe", passwordEncoder.encode(PASSWORD), "Joe Doe", EMAIL, LocalDate.of(1990, 1, 1));
	}

	private User persistConfirmedUser() {
		User user = newUser();
		// Sets the account to ACTIVE status before persisting it
		user.confirm();
		return userRepository.save(user);
	}

	private User persistPendingUser() {
		return userRepository.save(newUser());
	}

	private void assertTokenIsPersisted(User user, TokenPurpose tokenPurpose) {
		List<Token> tokens = tokenRepository.findAllByUser(user);
		assertEquals(1, tokens.size(), "Expected exactly one token for the user");

		Token token = tokens.get(0);
		assertAll(
				() -> assertEquals(tokenPurpose, token.getPurpose()),
				() -> assertNull(token.getUsedAt())
				);
	}

	// Waits for the notification and checks it went through the outbox.
	private NotificationEvent assertNotificationIsPublished() {
		List<ConsumerRecord<String, NotificationEvent>> records =
				KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");

		await().atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertTrue(outboxRepository.findAll().isEmpty()));

		return records.get(0).value();
	}

	private void assertEmailWithLinkIsSent(NotificationType type, String path) {
		NotificationEvent event = assertNotificationIsPublished();

		Matcher matcher = TOKEN_PATTERN.matcher(event.message());
		assertTrue(matcher.find(), "No token found in the link");
		String expectedLink = frontEndUrl + path + "?token=" + matcher.group(1);

		assertAll(
				() -> assertEquals(type.getSubject(), event.subject()),
				() -> assertEquals(type.getMessageText().formatted(expectedLink), event.message()),
				() -> assertEquals(EMAIL, event.emailAddress())
		);
	}

}