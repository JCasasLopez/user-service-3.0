package dev.jcasaslopez.user.kafka;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.kafka.producer.NotificationEventProducer;
import dev.jcasaslopez.user.service.AccountService;
import dev.jcasaslopez.user.util.KafkaTestHelper;

public class KafkaProducerIntegrationTest extends BaseIntegrationTest {

@Value("${kafka.topic.name.notifications}") private String topicName;
	
	private KafkaConsumer<String, NotificationEvent> consumer;
	@Autowired NotificationEventProducer notificationProducer;
	@Autowired AccountService service;
	
	private static final UserRequestDto USER = new UserRequestDto(
		    "joe.doe",
		    "D0eP@ssw0rd123",
		    "Joe Doe",
		    "joe.doe@example.com",
		    LocalDate.of(1990, 1, 1)
		);

	@AfterEach
	void tearDown() {
	    if (consumer != null) {
	        consumer.close();
	    }
	}

	@Test
    void kafka_producer_successfully_publishes_notification_event() {
        // Arrange
        consumer = KafkaTestHelper.createNotificationConsumer(kafkaContainer.getBootstrapServers(), topicName);

        // Act
        service.initiateRegistration(USER);
        notificationProducer.processOutboxEvents();
        
        List<ConsumerRecord<String, NotificationEvent>> records = KafkaTestHelper.pollRecords(consumer, Duration.ofSeconds(2));

        // Assert
        assertFalse(records.isEmpty(), "No NotificationEvent received within 10 seconds");
		NotificationEvent event = records.get(0).value();
		
        // We only validate that the event payload has been committed to the Kafka topic and has the correct structure 
        // (it is a NotificationEvent object).
        // We do not need to verify the specific content of every field, as: 
        // 1) That is already done in the EventPublisher unit test, and
        // 2) It would couple the test to the NotificationType enum.
        assertAll(
        	    () -> assertFalse(event.subject().isBlank()),
        	    () -> assertFalse(event.message().isBlank()),
        	    () -> assertFalse(event.emailAddress().isBlank()),
        	    () -> assertEquals(0, outboxRepository.count()),
        	    () -> assertEquals(USER.email(), event.emailAddress())
        	);
    }
}