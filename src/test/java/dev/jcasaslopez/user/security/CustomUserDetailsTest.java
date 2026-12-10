package dev.jcasaslopez.user.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;

public class CustomUserDetailsTest {
	
	@ParameterizedTest
	@EnumSource(AccountStatus.class)
	void only_active_accounts_are_enabled(AccountStatus status) {
		// Arrange
		User user = new User("joedoe", "hashedPassword", "Joe Doe", "joe.doe@example.com", LocalDate.of(1990, 1, 1));
		ReflectionTestUtils.setField(user, "accountStatus", status);
		CustomUserDetails userDetails = new CustomUserDetails(user);

		// Act
		boolean enabled = userDetails.isEnabled();

		// Assert
		assertEquals(status == AccountStatus.ACTIVE, enabled);
	}

}
