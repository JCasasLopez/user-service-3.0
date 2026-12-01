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
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionTemplate;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.ConfirmAccountRequest;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.service.TokenService;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class ConfirmRegisterIntegrationTest extends BaseIntegrationTest {

	@Autowired private TokenService tokenService;
	@Autowired private TransactionTemplate transactionTemplate;

	@Value("${kafka.topic.name.notifications}") private String topicName;
	private KafkaConsumer<String, NotificationEvent> consumer;

	@BeforeEach
	void setUp() {
		consumer = KafkaTestHelper.createNotificationConsumer(kafkaContainer.getBootstrapServers(), topicName);
	}

	@AfterEach
	void tearDown() {
		consumer.close();
	}

	@Test
	void confirm_account_endpoint_happy_path() {
		// Arrange
		// Kafka consumer created in setUp().
		User user = userRepository.save(createPendingUser());
		String token = transactionTemplate.execute(status -> tokenService.issue(user, TokenPurpose.ACCOUNT_CONFIRMATION));
		ConfirmAccountRequest request = new ConfirmAccountRequest(token);

		// Act
		RestTestClient.ResponseSpec response = sendConfirmationRequest(request);

		// Assert
		response.expectStatus().isOk();
		assertAccountSetToActive(user.getUsername());
		assertTokenMarkedAsUsed(user);
		assertConfirmationEmailSent(user.getEmail());
	}
	
	// Helpers

	private User createPendingUser() {
		return new User(
				"joe.doe",
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1)
				);
	}

	private RestTestClient.ResponseSpec sendConfirmationRequest(ConfirmAccountRequest request) {
		return restTestClient.post()
				.uri(Endpoints.ACCOUNT_CONFIRMATION_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}

	private void assertAccountSetToActive(String username) {
		User user = userRepository.findByUsername(username)
				.orElseThrow(() -> new AssertionError("User not persisted"));

		assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
	}
	
	private void assertTokenMarkedAsUsed(User user) {
		List<Token> tokens = tokenRepository.findAllByUser(user);
		assertEquals(1, tokens.size(), "Expected exactly one token for the user");

		Token token = tokens.get(0);

		assertNotNull(token.getUsedAt());
	}

	// Expected content comes from NotificationType, so changing the template doesn't break the test.
	private void assertConfirmationEmailSent(String email) {
		List<ConsumerRecord<String, NotificationEvent>> records =
				KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");

		NotificationEvent event = records.get(0).value();

		assertAll(
				() -> assertEquals(NotificationType.CREATE_ACCOUNT.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.CREATE_ACCOUNT.getMessageText(), event.message()),
				() -> assertEquals(email, event.emailAddress()),
				() -> await().atMost(Duration.ofSeconds(2))
				.untilAsserted(() -> assertTrue(outboxRepository.findAll().isEmpty()))
				);
	}

}