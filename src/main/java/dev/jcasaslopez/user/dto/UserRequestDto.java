package dev.jcasaslopez.user.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "UserRequestDto", description = "Data required to create a new user")
public record UserRequestDto(

	@Schema(description = "Username between 6 and 20 characters", example = "john_doe")
	@NotBlank(message = "Username field is required")
	@Size(min = 6, max = 20, message = "Username must be between 6 and 20 characters")
	String username,

	@Schema(description = "Secure password (min 8 chars, upper/lowercase, number and symbol)",
	        example = "Secure@123")
	@NotBlank(message = "Password field is required")
	@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&.,:;#_\\-])[A-Za-z\\d@$!%*?&.,:;#_\\-]{8,}$",
	         message = "Password must have at least 8 characters, including one upper-case letter, one lower-case letter, a number and a symbol")
	String password,

	@Schema(description = "Full name of the user", example = "John Doe")
	@NotBlank(message = "Full name field is required")
	@Size(max = 30, message = "Full name must be at most 30 characters")
	String fullName,

	@Schema(description = "User email address", example = "john@example.com")
	@NotBlank(message = "Email field is required")
	@Email(message = "Email must have a correct email format")
	@Size(max = 254, message = "Email must be at most 254 characters")
	String email,

	@Schema(description = "Date of birth in ISO format (yyyy-MM-dd)", example = "1990-05-20")
	@NotNull(message = "Date of birth field is required")
	@Past(message = "Date of birth must be in the past")
	LocalDate dateOfBirth

) {}