package dev.jcasaslopez.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.exception.UsernameAlreadyTakenException;
import dev.jcasaslopez.user.security.SecurityConfig;
import dev.jcasaslopez.user.service.AccountService;
import dev.jcasaslopez.user.utilities.Endpoints;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = AccountController.class)
@Import(SecurityConfig.class)
public class RegisterWebTest {
	
	@Autowired MockMvc mockMvc;
	@Autowired ObjectMapper mapper;
	@MockitoBean AccountService accountService;
	
	@Test
	void register_endpoint_returns_409_when_username_already_exists() throws Exception {
		// Arrange
		UserRequestDto user = new UserRequestDto(
				"joe.doe",
				"D0eP@ssw0rd123",
				"Joe Doe",
				"joe.doe@example.com",
				LocalDate.of(1990, 1, 1)
		);	
			
		doThrow(new UsernameAlreadyTakenException("Username already taken: " + user.username())).when(accountService).initiateRegistration(any());
		
		// Act & Assert
		mockMvc.perform(post(Endpoints.REGISTRATION_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsString(user)))
		.andExpect(status().isConflict())
		.andExpect(jsonPath("$.status").value("409 CONFLICT"));
		
	}

}
