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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.mapper.UserMapper;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class RegisterIntegrationTest extends BaseIntegrationTest {
	
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private UserMapper userMapper;

	@Value("${frontend.url}") private String frontEndUrl;
	@Value("${frontend.paths.account-confirmation}") private String accountConfirmationPath;
	@Value("${kafka.topic.name.notifications}") private String topicName;
	private KafkaConsumer<String, NotificationEvent> consumer;
	private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");
	private static final UserRequestDto USER = new UserRequestDto(
			"joe.doe",
			"D0eP@ssw0rd123",
			"Joe Doe",
			"joe.doe@example.com",
			LocalDate.of(1990, 1, 1)
	);	
	private static final String EXISTING_USER_PASSWORD = "Ex1st1ngP@ss123";
	
	@BeforeEach
	void setUp() {
		consumer = KafkaTestHelper.createNotificationConsumer(kafkaContainer.getBootstrapServers(), topicName);
	}

	@AfterEach
	void tearDown() {
		consumer.close();
	}
	
	@Test
	void register_endpoint_happy_path() {
		// Arrange
		// Kafka consumer created in setUp().

		// Act
		RestTestClient.ResponseSpec response = sendRegistrationRequest();

		// Assert
		response.expectStatus().isAccepted();
		User user = assertUserIsPersisted();
		assertTokenIsPersisted(user);
		assertConfirmationEmailIsSent();
	}
	
	@Test
	void register_endpoint_notifies_owner_when_email_belongs_to_active_account() {
		// Arrange
		// Kafka consumer created in setUp().
		User existingUser = persistExistingActiveUser();

		// Act
		RestTestClient.ResponseSpec response = sendRegistrationRequest();

		// Assert
		response.expectStatus().isAccepted();
		User reloadedUser = userRepository.findById(existingUser.getIdUser())
				.orElseThrow(() -> new AssertionError("Existing user not found"));

		assertAll(
				// The new registration is not persisted, only the existing user stays in the database
				() -> assertEquals(1, userRepository.count()),

				// The new registration's password does not overwrite the existing one
				() -> assertTrue(passwordEncoder.matches(EXISTING_USER_PASSWORD, reloadedUser.getPassword())),

				// The email already exists, so no token is issued
				() -> assertEquals(0, tokenRepository.count())
		);
		assertRegistrationAttemptSent();
	}
	
	@Test
	void register_endpoint_returns_conflict_when_username_and_email_belong_to_different_accounts() {
		// Arrange
		// Account A owns the requested username, account B owns the requested email
		persistUserWithRequestedUsername();
		persistExistingActiveUser();

		// Act
		RestTestClient.ResponseSpec response = sendRegistrationRequest();

		// Assert
		// Anything other than 409 would reveal that the email is registered
		response.expectStatus().isEqualTo(HttpStatus.CONFLICT);
	}
	
	@Test
	void register_endpoint_resends_confirmation_when_email_belongs_to_pending_account() {
		// Arrange
		// Kafka consumer created in setUp().
		sendRegistrationRequest();
		// Consumes the first confirmation email so it is not mistaken for the resent one
		assertNotificationIsPublished();

		// Act
		RestTestClient.ResponseSpec response = sendRegistrationRequest();

		// Assert
		response.expectStatus().isAccepted();
		User user = userRepository.findByUsername(USER.username())
				.orElseThrow(() -> new AssertionError("User not persisted"));
		List<Token> tokens = tokenRepository.findAllByUser(user);

		assertAll(
				// The second registration does not create a new user
				() -> assertEquals(1, userRepository.count()),

				// The first token is revoked and a new one is issued
				() -> assertEquals(2, tokens.size()),
				() -> assertEquals(1, tokens.stream().filter(token -> token.getUsedAt() == null).count())
		);
		assertConfirmationEmailIsSent();
	}
	
	// Helpers

	private RestTestClient.ResponseSpec sendRegistrationRequest() {
		return restTestClient.post()
				.uri(Endpoints.REGISTRATION_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(USER)
				.exchange();
	}
	
	private User persistExistingActiveUser() {
		UserRequestDto existingUser = new UserRequestDto(
				"other.guy",
				EXISTING_USER_PASSWORD,
				"Other Guy",
				USER.email(),
				LocalDate.of(1995, 1, 1)
		);

		User user = userMapper.toEntity(existingUser, passwordEncoder.encode(EXISTING_USER_PASSWORD));
		
		// Sets the account to ACTIVE status
		user.confirm();
		return userRepository.save(user);
	}
	
	private User persistUserWithRequestedUsername() {
		UserRequestDto existingUser = new UserRequestDto(
				USER.username(),
				EXISTING_USER_PASSWORD,
				"Jane Doe",
				"jane.doe@example.com",
				LocalDate.of(1992, 1, 1)
		);

		User user = userMapper.toEntity(existingUser, passwordEncoder.encode(EXISTING_USER_PASSWORD));
		user.confirm();
		return userRepository.save(user);
	}
	
	private User assertUserIsPersisted() {
		User user = userRepository.findByUsername(USER.username())
				.orElseThrow(() -> new AssertionError("User not persisted"));
		
		assertAll(
				() -> assertEquals(AccountStatus.PENDING_CONFIRMATION, user.getAccountStatus()),
				() -> assertTrue(passwordEncoder.matches(USER.password(), user.getPassword()))
		);
		return user;
	}
	
	private void assertTokenIsPersisted(User user) {
		List<Token> tokens = tokenRepository.findAllByUser(user);
		assertEquals(1, tokens.size(), "Expected exactly one token for the user");

		Token token = tokens.get(0);
		assertAll(
				() -> assertEquals(TokenPurpose.ACCOUNT_CONFIRMATION, token.getPurpose()),
				() -> assertNull(token.getUsedAt())
		);
	}
	
	// Waits for the notification and checks it went through the outbox.
	private NotificationEvent assertNotificationIsPublished() {
		List<ConsumerRecord<String, NotificationEvent>> records =
				KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");

		await().atMost(Duration.ofSeconds(2))
				.untilAsserted(() -> assertTrue(outboxRepository.findAll().isEmpty()));

		return records.get(0).value();
	}

	private void assertConfirmationEmailIsSent() {
		NotificationEvent event = assertNotificationIsPublished();

		Matcher matcher = TOKEN_PATTERN.matcher(event.message());
		assertTrue(matcher.find(), "No token found in the confirmation link");
		String expectedLink = frontEndUrl + accountConfirmationPath + "?token=" + matcher.group(1);

		assertAll(
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getMessageText().formatted(expectedLink), event.message()),
				() -> assertEquals(USER.email(), event.emailAddress())
		);
	}

	private void assertRegistrationAttemptSent() {
		NotificationEvent event = assertNotificationIsPublished();

		assertAll(
				() -> assertEquals(NotificationType.REGISTRATION_ATTEMPT.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.REGISTRATION_ATTEMPT.getMessageText(), event.message()),
				() -> assertEquals(USER.email(), event.emailAddress())
		);
	}
}