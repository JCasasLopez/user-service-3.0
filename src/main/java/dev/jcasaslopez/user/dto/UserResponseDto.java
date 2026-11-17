package dev.jcasaslopez.user.dto;

import java.time.LocalDate;

import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.enums.RoleName;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserResponseDto", description = "User data returned to the client")
public record UserResponseDto(
	Integer idUser,
	String username,
	String fullName,
	String email,
	LocalDate dateOfBirth,
	RoleName role,
	AccountStatus accountStatus
) {}
