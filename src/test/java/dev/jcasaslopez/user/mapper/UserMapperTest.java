package dev.jcasaslopez.user.mapper;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.dto.UserResponseDto;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.enums.RoleName;
import dev.jcasaslopez.user.mapper.UserMapper;

public class UserMapperTest {

	private final UserMapper mapper = new UserMapper();

	@Test
	void maps_request_dto_to_entity_with_default_role_and_status() {
		// Arrange
		UserRequestDto dto = new UserRequestDto(
				"john_doe", "Secure@123", "John Doe", "john@example.com", LocalDate.of(1990, 5, 20));

		// Act
		User user = mapper.toEntity(dto, "encodedPassword");

		// Assert
		assertAll(
				() -> assertNull(user.getIdUser()),
				() -> assertEquals("john_doe", user.getUsername()),
				() -> assertEquals("encodedPassword", user.getPassword()),
				() -> assertEquals("John Doe", user.getFullName()),
				() -> assertEquals("john@example.com", user.getEmail()),
				() -> assertEquals(LocalDate.of(1990, 5, 20), user.getDateOfBirth()),
				() -> assertEquals(RoleName.ROLE_USER, user.getRole()),
				() -> assertEquals(AccountStatus.ACTIVE, user.getAccountStatus())
				);
	}

	@Test
	void maps_entity_to_response_dto() {
		// Arrange
		User user = new User("john_doe", "encodedPassword", "John Doe", "john@example.com", LocalDate.of(1990, 5, 20));
		ReflectionTestUtils.setField(user, "idUser", 1);

		// Act
		UserResponseDto dto = mapper.toResponseDto(user);

		// Assert
		assertAll(
				() -> assertEquals(1, dto.idUser()),
				() -> assertEquals("john_doe", dto.username()),
				() -> assertEquals("John Doe", dto.fullName()),
				() -> assertEquals("john@example.com", dto.email()),
				() -> assertEquals(LocalDate.of(1990, 5, 20), dto.dateOfBirth()),
				() -> assertEquals(RoleName.ROLE_USER, dto.role()),
				() -> assertEquals(AccountStatus.ACTIVE, dto.accountStatus())
				);
	}
}