package dev.jcasaslopez.user.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import dev.jcasaslopez.user.enums.AccountStatus;

class UserTest {

	private static final int MAX_ATTEMPTS = 3;
	private static final Duration RESET_FAILED_ATTEMPTS_AFTER = Duration.ofMinutes(10);
	private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
	private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

	private User createUser() {
		return new User("john_doe", "encodedPassword", "John Doe", "john@example.com", LocalDate.of(1990, 5, 20));
	}

	private void lockUser(User user) {
		for (int i = 0; i < MAX_ATTEMPTS; i++) {
			user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		}
	}

	@Test
	void failed_login_below_max_attempts_does_not_lock_account() {
		// Arrange
		User user = createUser();

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);

		// Assert
		assertAll(
				() -> assertFalse(justLocked),
				() -> assertEquals(1, user.getFailedLoginAttempts()),
				() -> assertFalse(user.isLocked(NOW))
				);
	}

	@Test
	void failed_login_reaching_max_attempts_locks_account() {
		// Arrange
		User user = createUser();
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);

		// Assert
		assertAll(
				() -> assertTrue(justLocked),
				() -> assertEquals(NOW.plus(LOCK_DURATION), user.getLockedUntil()),
				() -> assertTrue(user.isLocked(NOW))
				);
	}

	@Test
	void failed_login_on_locked_account_does_not_extend_lock() {
		// Arrange
		User user = createUser();
		lockUser(user);

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW.plusMinutes(5));

		// Assert
		assertAll(
				() -> assertFalse(justLocked),
				() -> assertEquals(NOW.plus(LOCK_DURATION), user.getLockedUntil())
				);
	}

	@Test
	void failed_login_after_lock_expires_starts_counting_from_scratch() {
		// Arrange
		User user = createUser();
		lockUser(user);
		LocalDateTime afterLock = NOW.plus(LOCK_DURATION).plusMinutes(1);

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, afterLock);

		// Assert
		assertAll(
				() -> assertFalse(justLocked),
				() -> assertEquals(1, user.getFailedLoginAttempts()),
				() -> assertFalse(user.isLocked(afterLock))
				);
	}
	
	@Test
	void failed_login_after_reset_window_restarts_counter() {
		// Arrange
		User user = createUser();
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		LocalDateTime afterWindow = NOW.plus(RESET_FAILED_ATTEMPTS_AFTER).plusMinutes(1);

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, afterWindow);

		// Assert
		assertAll(
				() -> assertFalse(justLocked),
				() -> assertEquals(1, user.getFailedLoginAttempts()),
				() -> assertNull(user.getLockedUntil()));
	}

	@Test
	void failed_login_within_reset_window_keeps_counting() {
		// Arrange
		User user = createUser();
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, NOW);
		LocalDateTime withinWindow = NOW.plus(RESET_FAILED_ATTEMPTS_AFTER).minusMinutes(1);

		// Act
		boolean justLocked = user.registerFailedLogin(MAX_ATTEMPTS, LOCK_DURATION, RESET_FAILED_ATTEMPTS_AFTER, withinWindow);

		// Assert
		assertAll(
				() -> assertTrue(justLocked),
				() -> assertEquals(MAX_ATTEMPTS, user.getFailedLoginAttempts()));
	}

	@Test
	void confirm_activates_pending_account() {
		// Arrange
		User user = createUser();

		// Act
		user.confirm();

		// Assert
		assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
	}

	@Test
	void confirm_fails_when_account_is_not_pending() {
		// Arrange
		User user = createUser();
		user.confirm();

		// Act
		// Assert
		assertThrows(IllegalStateException.class, user::confirm);
	}
}