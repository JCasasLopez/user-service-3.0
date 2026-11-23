package dev.jcasaslopez.user.base;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

import tools.jackson.databind.ObjectMapper;

import dev.jcasaslopez.user.repository.OutboxRepository;
import dev.jcasaslopez.user.repository.TokenRepository;
import dev.jcasaslopez.user.repository.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

	@Autowired protected RestTestClient restTestClient;
	@Autowired protected ObjectMapper objectMapper;
	@Autowired protected UserRepository userRepository;
	@Autowired protected OutboxRepository outboxRepository;
	@Autowired protected TokenRepository tokenRepository;
	
	protected static final String secretKey = "MTIzNDU2Nzg5MEFCQ0RFRkdISUpLTE1OT1BRUlNUVVZXWFlaMDEyMzQ1Njc4OTA=";

	@ServiceConnection
	protected static final MySQLContainer mySQLContainer = new MySQLContainer("mysql:8.3");

	@ServiceConnection
	protected static final KafkaContainer kafkaContainer = new KafkaContainer(DockerImageName.parse("apache/kafka"));

	static {
		mySQLContainer.start();
		kafkaContainer.start();
	}

	@AfterEach
	void cleanDatabase() {
		tokenRepository.deleteAllInBatch();
		outboxRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();
	}

}
