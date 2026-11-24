package dev.jcasaslopez.user.dto;

import jakarta.validation.constraints.NotBlank;

public record ConfirmAccountRequest(@NotBlank String token) {}