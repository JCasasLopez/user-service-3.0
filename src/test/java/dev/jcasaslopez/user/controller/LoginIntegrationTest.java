package dev.jcasaslopez.user.controller;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.dto.LoginRequestDto;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.utilities.Endpoints;

public class LoginIntegrationTest extends BaseIntegrationTest {

	private static final String USERNAME = "joedoe";
	private static final String PASSWORD = "D0eP@ssw0rd123";
	private static final String WRONG_PASSWORD = "Wr0ngP@ssw0rd123";
	private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid username or password";

	@Value("${security.login.max-failed-attempts}")
	private int maxFailedAttempts;

	@Value("${security.login.lock-duration}")
	private Duration lockDuration;
	
	@Value("${security.login.reset-failed-attempts-after}") 
	Duration resetFailedAttemptsAfter;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void login_with_valid_credentials_returns_tokens_and_resets_failed_attempts() {
		// Arrange
		persistUserWithFailedLogins(maxFailedAttempts - 1);

		// Act
		RestTestClient.ResponseSpec response = sendLoginRequest(PASSWORD);

		// Assert
		response.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.details.accessToken").isNotEmpty()
				.jsonPath("$.details.refreshToken").isNotEmpty();

		assertEquals(0, reloadUser().getFailedLoginAttempts());
	}

	@Test
	void login_with_wrong_password_increments_failed_attempts_without_locking_account() {
		// Arrange
		persistUserWithFailedLogins(maxFailedAttempts - 2);

		// Act
		RestTestClient.ResponseSpec response = sendLoginRequest(WRONG_PASSWORD);

		// Assert
		expectInvalidCredentials(response);

		User reloadedUser = reloadUser();
		assertAll(
				() -> assertEquals(maxFailedAttempts - 1, reloadedUser.getFailedLoginAttempts()),
				() -> assertNull(reloadedUser.getLockedUntil()));
	}

	@Test
	void login_with_wrong_password_on_last_attempt_locks_account() {
		// Arrange
		persistUserWithFailedLogins(maxFailedAttempts - 1);

		// Act
		RestTestClient.ResponseSpec response = sendLoginRequest(WRONG_PASSWORD);

		// Assert
		expectInvalidCredentials(response);

		User reloadedUser = reloadUser();
		assertAll(
				() -> assertEquals(maxFailedAttempts, reloadedUser.getFailedLoginAttempts()),
				() -> assertNotNull(reloadedUser.getLockedUntil()));
	}

	@Test
	void login_into_locked_account_is_rejected_without_changing_failed_attempts_or_lock() {
		// Arrange
		persistUserWithFailedLogins(maxFailedAttempts);
		LocalDateTime lockedUntilBefore = reloadUser().getLockedUntil();

		// Act
		RestTestClient.ResponseSpec response = sendLoginRequest(PASSWORD);

		// Assert
		expectInvalidCredentials(response);

		User reloadedUser = reloadUser();
		assertAll(
				() -> assertEquals(maxFailedAttempts, reloadedUser.getFailedLoginAttempts()),
				() -> assertEquals(lockedUntilBefore, reloadedUser.getLockedUntil()));
	}

	// Helpers

	private RestTestClient.ResponseSpec sendLoginRequest(String password) {
		return restTestClient.post()
				.uri(Endpoints.LOGIN_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.body(new LoginRequestDto(USERNAME, password))
				.exchange();
	}

	private void expectInvalidCredentials(RestTestClient.ResponseSpec response) {
		response.expectStatus().isUnauthorized()
				.expectBody()
				.jsonPath("$.message").isEqualTo(INVALID_CREDENTIALS_MESSAGE);
	}

	private void persistUserWithFailedLogins(int failedLogins) {
		User user = new User(
				USERNAME,
				passwordEncoder.encode(PASSWORD),
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1));
		user.confirm();
		registerFailedLogins(user, failedLogins);
		userRepository.save(user);
	}

	private void registerFailedLogins(User user, int count) {
		for (int i = 0; i < count; i++) {
			user.registerFailedLogin(maxFailedAttempts, lockDuration, resetFailedAttemptsAfter, LocalDateTime.now());
		}
	}

	private User reloadUser() {
		return userRepository.findByUsername(USERNAME).orElseThrow();
	}
}