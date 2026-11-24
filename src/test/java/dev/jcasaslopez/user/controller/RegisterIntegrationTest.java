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
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class RegisterIntegrationTest extends BaseIntegrationTest {
	
	@Autowired private PasswordEncoder passwordEncoder;

	@Value("${frontend.url}") private String frontEndUrl;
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
		response.expectStatus().isCreated();
		User user = assertUserPersisted();
		assertTokenPersisted(user);
		assertConfirmationEmailSent();
	}
	
	// Helpers

	private RestTestClient.ResponseSpec sendRegistrationRequest() {
		return restTestClient.post()
				.uri(Endpoints.REGISTRATION_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(USER)
				.exchange();
	}

	private User assertUserPersisted() {
		User user = userRepository.findByUsername(USER.username())
				.orElseThrow(() -> new AssertionError("User not persisted"));
		
		assertAll(
				() -> assertEquals(AccountStatus.PENDING_CONFIRMATION, user.getAccountStatus()),
				() -> assertTrue(passwordEncoder.matches(USER.password(), user.getPassword()))
		);
		return user;
	}
	
	private void assertTokenPersisted(User user) {
		Token token = tokenRepository.findByUser(user)
				.orElseThrow(() -> new AssertionError("Token not persisted"));

		assertAll(
				() -> assertEquals(TokenPurpose.ACCOUNT_CONFIRMATION, token.getPurpose()),
				() -> assertNull(token.getUsedAt())
		);
	
	}

	// Expected content comes from NotificationType, so changing the template doesn't break the test.
	private void assertConfirmationEmailSent() {
		List<ConsumerRecord<String, NotificationEvent>> records =
				KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");

		NotificationEvent event = records.get(0).value();

		Matcher matcher = TOKEN_PATTERN.matcher(event.message());
		assertTrue(matcher.find(), "No token found in the confirmation link");
		String rawToken = matcher.group(1);
		
		assertAll(
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getMessageText().formatted(frontEndUrl, rawToken), event.message()),
				() -> assertEquals(USER.email(), event.emailAddress()),
				() -> await().atMost(Duration.ofSeconds(2))
				.untilAsserted(() -> assertTrue(outboxRepository.findAll().isEmpty()))
		);
	}
}