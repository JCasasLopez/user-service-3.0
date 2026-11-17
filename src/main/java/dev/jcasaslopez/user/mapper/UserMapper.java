package dev.jcasaslopez.user.mapper;

import org.springframework.stereotype.Component;

import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.dto.UserResponseDto;
import dev.jcasaslopez.user.entity.User;

@Component
public class UserMapper {

	public User toEntity(UserRequestDto dto, String encodedPassword) {
		return new User(
			dto.username(),
			encodedPassword,
			dto.fullName(),
			dto.email(),
			dto.dateOfBirth()
		);
	}

	public UserResponseDto toResponseDto(User user) {
		return new UserResponseDto(
			user.getIdUser(),
			user.getUsername(),
			user.getFullName(),
			user.getEmail(),
			user.getDateOfBirth(),
			user.getRole(),
			user.getAccountStatus()
		);
	}
}