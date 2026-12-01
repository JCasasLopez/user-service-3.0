package dev.jcasaslopez.user.dto;

import dev.jcasaslopez.user.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record PasswordResetConfirmRequestDto(@NotBlank String token, @NotBlank @ValidPassword String newPassword) {}