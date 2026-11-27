package dev.jcasaslopez.user.dto;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

// Our intention is not to test standard validations like @NotNull, @Past or @Email, as we assume that Hibernate 
// Validator handles them correctly. Instead, we focus on verifying the DTO object is correctly configured, that is, 
// the validations, and the messages launched when one of them is violated, are correct.
public class UserRequestDtoValidationTest {

	private static Validator validator;

	private static final String VALID_USERNAME = "Yorch22";
	private static final String VALID_PASSWORD = "Password123!";
	private static final String VALID_FULLNAME = "Jorge García";
	private static final String VALID_EMAIL = "123@test.com";
	private static final LocalDate VALID_DATE_OF_BIRTH = LocalDate.of(1990, 5, 15);

	private static final String INVALID_PASSWORD_MESSAGE = "Password must be between 8 and 72 characters, including one upper-case letter, one lower-case letter, a number and a symbol";
	private static final String REQUIRED_USERNAME_MESSAGE = "Username field is required";
	private static final String USERNAME_LENGTH_MESSAGE = "Username must be between 6 and 20 characters";
	private static final String REQUIRED_PASSWORD_MESSAGE = "Password field is required";
	private static final String REQUIRED_FULLNAME_MESSAGE = "Full name field is required";
	private static final String FULLNAME_LENGTH_MESSAGE = "Full name must be at most 30 characters";
	private static final String REQUIRED_EMAIL_MESSAGE = "Email field is required";
	private static final String EMAIL_FORMAT_MESSAGE = "Email must have a correct email format";
	private static final String EMAIL_LENGTH_MESSAGE = "Email must be at most 254 characters";
	private static final String REQUIRED_DOB_MESSAGE = "Date of birth field is required";
	private static final String PAST_DOB_MESSAGE = "Date of birth must be in the past";

	@BeforeAll
	static void setUp() {
		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@Test
	@DisplayName("Valid UserRequestDto should pass validation")
	void user_request_dto_with_valid_data_passes_validation() {
		// Arrange
		UserRequestDto userDto = new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH);

		// Act
		Set<ConstraintViolation<UserRequestDto>> violations = validator.validate(userDto);

		// Assert
		assertTrue(violations.isEmpty(), "There should be no violations");
	}

	@ParameterizedTest
	@MethodSource("provideValidBoundaryUserDtos")
	@DisplayName("UserRequestDto should pass validation for values exactly on the limits")
	void user_request_dto_with_values_on_the_limits_passes_validation(UserRequestDto validUserDto) {
		// Act
		Set<ConstraintViolation<UserRequestDto>> violations = validator.validate(validUserDto);

		// Assert
		assertTrue(violations.isEmpty(), "There should be no violations");
	}

	@ParameterizedTest
	@MethodSource("provideUserDtoViolations")
	@DisplayName("UserRequestDto should fail validation for boundary, size, and format errors")
	void user_request_dto_with_invalid_data_fails_validation(UserRequestDto invalidUserDto, String violationMessage) {
		// Act
		Set<ConstraintViolation<UserRequestDto>> violations = validator.validate(invalidUserDto);

		// Assert
		assertAll(() -> assertEquals(1, violations.size(), "Expected exactly 1 violation"),
				() -> assertTrue(violations.stream().anyMatch(v -> v.getMessage().equals(violationMessage))));
	}

	// Blank values may break more than one rule (e.g. required + length), so we only check
	// that the "required" message is among the violations.
	@ParameterizedTest
	@MethodSource("provideBlankFieldUserDtos")
	@DisplayName("UserRequestDto should fail validation for blank text fields")
	void user_request_dto_with_blank_field_fails_validation(UserRequestDto invalidUserDto, String violationMessage) {
		// Act
		Set<ConstraintViolation<UserRequestDto>> violations = validator.validate(invalidUserDto);

		// Assert
		assertTrue(violations.stream().anyMatch(v -> v.getMessage().equals(violationMessage)));
	}

	// ************** HELPER METHODS **************

	// Builds a well-formed email of the given length (local part of 64 chars, domain labels of at most 63)
	private static String emailOfLength(int length) {
		String localPart = "a".repeat(64) + "@";
		String tld = ".com";
		int remaining = length - localPart.length() - tld.length();
		String domain = "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(remaining - 128);
		return localPart + domain + tld;
	}

	// ************** DATA PROVIDER METHODS **************

	static Stream<Arguments> provideValidBoundaryUserDtos() {
		return Stream.of(
				// Username with minimum length (6)
				Arguments.of(new UserRequestDto("a".repeat(6), VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH)),

				// Username with maximum length (20)
				Arguments.of(new UserRequestDto("a".repeat(20), VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH)),

				// Password with minimum length (8)
				Arguments.of(new UserRequestDto(VALID_USERNAME, "Passw12!", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH)),

				// Password with maximum length (72)
				Arguments.of(new UserRequestDto(VALID_USERNAME, "Aa1!" + "a".repeat(68), VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH)),
				
				// Full name with maximum length (30)
				Arguments.of(new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, "a".repeat(30), VALID_EMAIL, VALID_DATE_OF_BIRTH)),

				// Email with maximum length (254)
				Arguments.of(new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, emailOfLength(254), VALID_DATE_OF_BIRTH))
				);
	}

	static Stream<Arguments> provideUserDtoViolations() {
		return Stream.of(
				// Username is null
				Arguments.of(
						new UserRequestDto(null, VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_USERNAME_MESSAGE),

				// Username too short (min=6)
				Arguments.of(
						new UserRequestDto("a".repeat(5), VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						USERNAME_LENGTH_MESSAGE),

				// Username too long (max=20)
				Arguments.of(
						new UserRequestDto("a".repeat(21), VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						USERNAME_LENGTH_MESSAGE),

				// Password is null
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, null, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_PASSWORD_MESSAGE),

				// Password misses a symbol
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "Password123", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						INVALID_PASSWORD_MESSAGE),

				// Password misses a capital letter
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "password123!", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						INVALID_PASSWORD_MESSAGE),

				// Password misses a number
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "Password!", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						INVALID_PASSWORD_MESSAGE),

				// Password misses a lower-case letter
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "PASSWORD123!", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						INVALID_PASSWORD_MESSAGE),

				// Password too short (min=8)
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "Pass12%", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						INVALID_PASSWORD_MESSAGE),
				
				// Password too long (max=72)
				Arguments.of(
				        new UserRequestDto(VALID_USERNAME, "Aa1!" + "a".repeat(69), VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
				        INVALID_PASSWORD_MESSAGE),

				// Full name is null
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, null, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_FULLNAME_MESSAGE),

				// Full name too long (max=30)
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, "a".repeat(31), VALID_EMAIL, VALID_DATE_OF_BIRTH),
						FULLNAME_LENGTH_MESSAGE),

				// Email is null
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, null, VALID_DATE_OF_BIRTH),
						REQUIRED_EMAIL_MESSAGE),

				// Email must have a correct format (@Email)
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, "123_test.com", VALID_DATE_OF_BIRTH),
						EMAIL_FORMAT_MESSAGE),

				// Email too long (max=254)
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, emailOfLength(255), VALID_DATE_OF_BIRTH),
						EMAIL_LENGTH_MESSAGE),

				// Date of birth is null
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, null),
						REQUIRED_DOB_MESSAGE),

				// Date of birth is today (@Past excludes today)
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, LocalDate.now()),
						PAST_DOB_MESSAGE),

				// Date of birth is in the future
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, LocalDate.now().plusDays(1)),
						PAST_DOB_MESSAGE)
				);
	}

	static Stream<Arguments> provideBlankFieldUserDtos() {
		return Stream.of(
				// Username is blank
				Arguments.of(
						new UserRequestDto("   ", VALID_PASSWORD, VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_USERNAME_MESSAGE),

				// Password is blank
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, "   ", VALID_FULLNAME, VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_PASSWORD_MESSAGE),

				// Full name is blank
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, "   ", VALID_EMAIL, VALID_DATE_OF_BIRTH),
						REQUIRED_FULLNAME_MESSAGE),

				// Email is blank
				Arguments.of(
						new UserRequestDto(VALID_USERNAME, VALID_PASSWORD, VALID_FULLNAME, "   ", VALID_DATE_OF_BIRTH),
						REQUIRED_EMAIL_MESSAGE)
				);
	}
}