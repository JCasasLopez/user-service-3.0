package dev.jcasaslopez.user.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.base.BaseIntegrationTest;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;

public class AccountServiceIntegrationTest extends BaseIntegrationTest {

	@Autowired private AccountService accountService;

	@Test
	void cleanup_deletes_only_pending_users_without_a_valid_confirmation_token() {
		// Arrange
		User expired = userRepository.save(newUser("expired.user"));
		persistConfirmationToken(expired, "a".repeat(64), LocalDateTime.now().minusHours(1));

		User pending = userRepository.save(newUser("pending.user"));
		persistConfirmationToken(pending, "b".repeat(64), LocalDateTime.now().plusHours(1));

		User active = newUser("active.user");
		active.confirm();
		userRepository.save(active);

		// Act
		accountService.deleteExpiredPendingUsers();

		// Assert
		assertAll(
				() -> assertFalse(userRepository.findByUsername("expired.user").isPresent()),
				() -> assertTrue(userRepository.findByUsername("pending.user").isPresent()),
				() -> assertTrue(userRepository.findByUsername("active.user").isPresent()),

				// The expired user's token is deleted by cascade
				() -> assertEquals(1, tokenRepository.count())
		);
	}

	// Helpers

	private User newUser(String username) {
		return new User(username, "encodedPassword", "Joe Doe",
				username + "@example.com", LocalDate.of(1990, 1, 1));
	}

	private void persistConfirmationToken(User user, String tokenHash, LocalDateTime expiresAt) {
		tokenRepository.save(new Token(tokenHash, user, TokenPurpose.ACCOUNT_CONFIRMATION, expiresAt));
	}
}