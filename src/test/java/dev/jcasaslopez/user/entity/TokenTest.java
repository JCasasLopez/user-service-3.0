package dev.jcasaslopez.user.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;

class TokenTest {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

	private Token createToken(LocalDateTime expiresAt) {
		User user = new User("username", "password", "Full Name", "user@example.com", LocalDate.of(1990, 1, 1));
		return new Token("hash", user, TokenPurpose.ACCOUNT_CONFIRMATION, expiresAt);
	}

	@Test
	void token_is_valid_when_unused_and_not_expired() {
		// Arrange
		Token token = createToken(NOW.plusMinutes(15));

		// Act
		boolean valid = token.isValid(NOW);

		// Assert
		assertTrue(valid);
	}

	@Test
	void token_is_invalid_once_used() {
		// Arrange
		Token token = createToken(NOW.plusMinutes(15));

		// Act
		token.markAsUsed(NOW);

		// Assert
		assertAll(
				() -> assertFalse(token.isValid(NOW)),
				() -> assertEquals(NOW, token.getUsedAt()));
	}

	@Test
	void token_is_invalid_when_expired() {
		// Arrange
		Token token = createToken(NOW.minusMinutes(1));

		// Act
		boolean valid = token.isValid(NOW);

		// Assert
		assertFalse(valid);
	}

	@Test
	void token_is_invalid_at_exact_expiration_time() {
		// Arrange
		Token token = createToken(NOW);

		// Act
		boolean valid = token.isValid(NOW);

		// Assert
		assertFalse(valid);
	}

	@Test
	void mark_as_used_twice_throws_exception() {
		// Arrange
		Token token = createToken(NOW.plusMinutes(15));
		token.markAsUsed(NOW);

		// Act & Assert
		assertThrows(IllegalStateException.class, () -> token.markAsUsed(NOW));
	}

}