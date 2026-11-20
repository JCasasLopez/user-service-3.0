package dev.jcasaslopez.user.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.exception.InvalidTokenException;
import dev.jcasaslopez.user.repository.TokenRepository;

class TokenServiceTest {

	@Test
	void verify_throws_exception_when_purpose_does_not_match() {
		// Arrange
		User user = new User("username", "password", "Full Name", "user@example.com", LocalDate.of(1990, 1, 1));
		Token token = new Token("hash", user, TokenPurpose.ACCOUNT_CONFIRMATION, LocalDateTime.now().plusMinutes(15));

		TokenRepository tokenRepository = mock(TokenRepository.class);
		when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));
		TokenService tokenService = new TokenService(tokenRepository);

		// Act & Assert
		assertAll(
				() -> assertThrows(InvalidTokenException.class,
						() -> tokenService.verify("rawToken", TokenPurpose.PASSWORD_RESET)),
				() -> assertNull(token.getUsedAt()));
	}

}