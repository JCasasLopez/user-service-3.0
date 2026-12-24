package dev.jcasaslopez.user.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionTemplate;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.RefreshTokenRequestDto;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.service.TokenService;
import dev.jcasaslopez.user.utilities.Endpoints;

public class LogoutIntegrationTest extends BaseIntegrationTest {
	
	@Autowired private TokenService tokenService;
	@Autowired private TransactionTemplate transactionTemplate;
	
	private final String username = "joedoe";
	
	@Test
	void logout_happy_path() {
		// Arrange
		User user = persistUser();
		String refreshToken = transactionTemplate.execute(status -> tokenService.issue(user, TokenPurpose.REFRESH));

		// Act
		RestTestClient.ResponseSpec response = sendLogoutRequest(refreshToken);

		// Assert
		response.expectStatus().isOk();
		assertNotNull(tokenRepository.findAllByUser(user).get(0).getUsedAt());
	}
	
	@Test
	void logout_succeeds_even_with_invalid_token() {
		// Arrange
		String refreshToken = "Invalid refresh token";

		// Act
		RestTestClient.ResponseSpec response = sendLogoutRequest(refreshToken);

		// Assert
		response.expectStatus().isOk();
	}

	// Helpers

	private RestTestClient.ResponseSpec sendLogoutRequest(String refreshToken) {
		return restTestClient.post()
				.uri(Endpoints.LOGOUT_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RefreshTokenRequestDto(refreshToken))
				.exchange();
	}

	private User persistUser() {
		User user = new User(
				username,
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1));
		user.confirm();
		return userRepository.save(user);
	}

}
