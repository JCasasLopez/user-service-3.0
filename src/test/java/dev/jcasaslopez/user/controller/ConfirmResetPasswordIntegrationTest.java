package dev.jcasaslopez.user.controller;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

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
import org.springframework.transaction.support.TransactionTemplate;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.PasswordResetConfirmRequestDto;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.service.TokenService;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class ConfirmResetPasswordIntegrationTest extends BaseIntegrationTest {
	
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private TokenService tokenService;
	@Autowired private TransactionTemplate transactionTemplate;
	@Value("${kafka.topic.name.notifications}") private String topicName;

	private KafkaConsumer<String, NotificationEvent> consumer;
	private static final String PASSWORD = "D0eP@ssw0rd123";
	private static final String NEW_PASSWORD = "NewPassword123%";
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
	void confirm_reset_password_endpoint_happy_path() {
		// Arrange
		User user = persistUser();
		String token = transactionTemplate.execute(status -> tokenService.issue(user, TokenPurpose.PASSWORD_RESET));
		// A session opened before the reset
		transactionTemplate.execute(status -> tokenService.issue(user, TokenPurpose.REFRESH));
		PasswordResetConfirmRequestDto request = new PasswordResetConfirmRequestDto(token, NEW_PASSWORD);

		// Act
		RestTestClient.ResponseSpec response = sendConfirmationRequest(request);

		// Assert
		response.expectStatus().isOk();
		assertTokenMarkedAsUsed(user);
		assertRefreshTokensRevoked(user);
		assertConfirmationEmailSent(EMAIL);
		assertPasswordIsChanged();
	}
	
	@Test
	void confirm_reset_password_rejects_already_used_token() {
		// Arrange
		User user = persistUser();
		String token = transactionTemplate.execute(status -> tokenService.issue(user, TokenPurpose.PASSWORD_RESET));
		sendConfirmationRequest(new PasswordResetConfirmRequestDto(token, NEW_PASSWORD));

		// Act
		RestTestClient.ResponseSpec response =
				sendConfirmationRequest(new PasswordResetConfirmRequestDto(token, "An0therP@ss123"));

		// Assert
		response.expectStatus().isBadRequest();
		User reloadedUser = userRepository.findByEmail(EMAIL).orElseThrow();

		// The second request does not overwrite the password set with the first one
		assertTrue(passwordEncoder.matches(NEW_PASSWORD, reloadedUser.getPassword()));
	}
	
	// Helpers

	private User persistUser() {
		User user = new User("joe.doe", passwordEncoder.encode(PASSWORD), "Joe Doe", EMAIL, LocalDate.of(1990, 1, 1));
		// Sets the account to ACTIVE status before persisting it
		user.confirm();
		return userRepository.save(user);
	}
	
	private RestTestClient.ResponseSpec sendConfirmationRequest(PasswordResetConfirmRequestDto request) {
		return restTestClient.post()
				.uri(Endpoints.PASSWORD_RESET_CONFIRM_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}
	
	private void assertTokenMarkedAsUsed(User user) {
		List<Token> tokens = tokenRepository.findAllByUser(user).stream()
				.filter(t -> t.getPurpose() == TokenPurpose.PASSWORD_RESET)
				.toList();
		assertEquals(1, tokens.size(), "Expected exactly one password reset token");
		assertNotNull(tokens.get(0).getUsedAt());
	}

	private void assertRefreshTokensRevoked(User user) {
		assertTrue(tokenRepository
				.findAllByUserAndPurposeAndUsedAtIsNull(user, TokenPurpose.REFRESH)
				.isEmpty(), "Refresh tokens should have been revoked");
	}

	private void assertPasswordIsChanged() {
		User reloadedUser = userRepository.findByEmail(EMAIL).orElseThrow();
		assertAll(
				() -> assertTrue(passwordEncoder.matches(NEW_PASSWORD, reloadedUser.getPassword())),
				() -> assertFalse(passwordEncoder.matches(PASSWORD, reloadedUser.getPassword()))
				);
	}

	// Expected content comes from NotificationType, so changing the template doesn't break the test.
	private void assertConfirmationEmailSent(String email) {
		List<ConsumerRecord<String, NotificationEvent>> records =
				KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");

		NotificationEvent event = records.get(0).value();

		assertAll(
				() -> assertEquals(NotificationType.RESET_PASSWORD.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.RESET_PASSWORD.getMessageText(), event.message()),
				() -> assertEquals(email, event.emailAddress()),
				() -> await().atMost(Duration.ofSeconds(2))
						.untilAsserted(() -> assertTrue(outboxRepository.findAll().isEmpty()))
				);
	}
}