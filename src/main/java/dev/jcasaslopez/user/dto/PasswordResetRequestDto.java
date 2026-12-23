package dev.jcasaslopez.user.dto;

import java.util.Locale;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record PasswordResetRequestDto(@NotBlank @Email String email) {
	
	public PasswordResetRequestDto {
		if (email != null) {
			email = email.toLowerCase(Locale.ROOT);
		}
	}
	
} 