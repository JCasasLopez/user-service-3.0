package dev.jcasaslopez.user.controller;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.AfterEach;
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
import dev.jcasaslopez.user.entity.NotificationOutbox;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.kafka.producer.NotificationEventProducer;
import dev.jcasaslopez.user.util.KafkaTestHelper;
import dev.jcasaslopez.user.utilities.Endpoints;

public class RegisterEndpointIntegrationTest extends BaseIntegrationTest {
	
	@Autowired NotificationEventProducer producer;
	@Autowired PasswordEncoder passwordEncoder;
	
	@Value("${frontend.url}") String frontEndUrl;
	@Value("${kafka.topic.name.notifications}") private String topicName;	
	private KafkaConsumer<String, NotificationEvent> consumer;
	
	@AfterEach
	void tearDown() {
	    if (consumer != null) {
	        consumer.close();
	    }
	}

	@Test
	void register_endpoint_happy_path() {
		// Arrange 
		UserRequestDto USER = new UserRequestDto(
				"joe.doe",
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1)
				);

		consumer = KafkaTestHelper.createNotificationConsumer(kafkaContainer.getBootstrapServers(), topicName);

		// Act
		RestTestClient.ResponseSpec response = restTestClient.post()
				.uri(Endpoints.REGISTRATION_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(USER)
				.exchange();
		
		producer.processOutboxEvents();
		
        List<ConsumerRecord<String, NotificationEvent>> records = KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));

		// Assert
		response.expectStatus().isOk();

		User user = userRepository.findByUsername(USER.username())
				.orElseThrow(() -> new AssertionError("User not persisted"));
		Token token = tokenRepository.findByUser(user)
				.orElseThrow(() -> new AssertionError("Token not persisted"));
		List<NotificationOutbox> outbox = outboxRepository.findAll();

		assertAll(
				() -> assertEquals(AccountStatus.PENDING_CONFIRMATION, user.getAccountStatus()),
				() -> assertEquals(TokenPurpose.ACCOUNT_CONFIRMATION, token.getPurpose()),
				() -> assertTrue(passwordEncoder.matches(USER.password(), user.getPassword())),
				() -> assertEquals(0, outbox.size())
				);
		
		assertFalse(records.isEmpty(), "No NotificationEvent received within 2 seconds");
		NotificationEvent event = records.get(0).value();
		
		String rawToken = event.message().split("token=")[1].split("\"")[0];
		assertAll(
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getSubject(), event.subject()),
				() -> assertEquals(NotificationType.VERIFY_EMAIL.getMessageText().formatted(frontEndUrl, rawToken), event.message()),
				() -> assertEquals(user.getEmail(), event.emailAddress())
		);
	}
}