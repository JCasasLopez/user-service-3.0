package dev.jcasaslopez.user.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionTemplate;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.AuthTokens;
import dev.jcasaslopez.user.dto.RefreshTokenRequestDto;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.repository.TokenRepository;
import dev.jcasaslopez.user.service.TokenService;
import dev.jcasaslopez.user.utilities.Endpoints;

public class RefreshIntegrationTest extends BaseIntegrationTest {
	
	@Autowired private TokenService tokenService;
	@Autowired private TransactionTemplate transactionTemplate;
	@Autowired private TokenRepository tokenRepository;

	@Test
	void refresh_happy_path() {
		// Arrange
		String token = transactionTemplate.execute(status ->tokenService.issue(persistUser(), TokenPurpose.REFRESH));
		
		// Act
		RestTestClient.ResponseSpec response = sendRefreshRequest(token);
		
		// Assert
		response.expectStatus().isOk()
		.expectBody()
		.jsonPath("$.details").value(AuthTokens.class, tokens -> {
			assertNotNull(tokens.accessToken());
			assertNotNull(tokens.refreshToken());
		});
		
		assertNotNull(tokenRepository.findAll().get(0).getUsedAt());
	}

	@Test
	void refresh_non_active_account_returns_401_and_still_marks_token_as_used() {
		// Arrange
		String token = transactionTemplate.execute(status ->tokenService.issue(persistUserWithoutConfirmation(), TokenPurpose.REFRESH));
		
		// Act
		RestTestClient.ResponseSpec response = sendRefreshRequest(token);
		
		// Assert
		response.expectStatus().isUnauthorized()
		.expectBody()
		.jsonPath("$.details").value(details -> assertNull(details));
		
		assertNotNull(tokenRepository.findAll().get(0).getUsedAt());
	}
	
	// Helpers
	
	private RestTestClient.ResponseSpec sendRefreshRequest(String refreshToken) {
		return restTestClient.post()
				.uri(Endpoints.REFRESH_TOKEN_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RefreshTokenRequestDto(refreshToken))
				.exchange();
	}
	
	private User persistUser() {
		User user = new User(
				"joedoe",
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1));
		user.confirm();
		return userRepository.save(user);
	}
	
	private User persistUserWithoutConfirmation() {
		User user = new User(
				"joedoe",
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1));
		return userRepository.save(user);
	}

}