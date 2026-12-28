package dev.jcasaslopez.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.jcasaslopez.classroom.shared.dto.StandardResponse;
import dev.jcasaslopez.user.dto.AuthTokens;
import dev.jcasaslopez.user.dto.LoginRequestDto;
import dev.jcasaslopez.user.dto.RefreshTokenRequestDto;
import dev.jcasaslopez.user.service.AuthenticationService;
import dev.jcasaslopez.user.utilities.Endpoints;
import jakarta.validation.Valid;

@RestController
public class AuthenticationController {
		
	private final AuthenticationService authenticationService;

	public AuthenticationController(AuthenticationService authenticationService) {
		this.authenticationService = authenticationService;
	}

	// 200 Login successful
	// 400 HttpMessageNotReadableException, MethodArgumentNotValidException
	// 401 BadCredentialsException, LockedException, DisabledException
	@PostMapping(value = Endpoints.LOGIN_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<StandardResponse<AuthTokens>> login(@Valid @RequestBody LoginRequestDto loginRequest) {
		AuthTokens authTokens = authenticationService.login(loginRequest.username(), loginRequest.password());
		StandardResponse<AuthTokens> response = new StandardResponse<>("Login successful", authTokens, HttpStatus.OK);
		return ResponseEntity.status(HttpStatus.OK).body(response);
	}
	
	// 200 Logout successful
	// 400 HttpMessageNotReadableException, MethodArgumentNotValidException
	@PostMapping(value = Endpoints.LOGOUT_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<StandardResponse<Void>> logout(@Valid @RequestBody RefreshTokenRequestDto refreshTokenRequest) {
		authenticationService.logout(refreshTokenRequest.refreshToken());
		StandardResponse<Void> response = new StandardResponse<>("Logout successful", null, HttpStatus.OK);
		return ResponseEntity.status(HttpStatus.OK).body(response);
	}
	
	// 200 Refresh successful
	// 400 HttpMessageNotReadableException, MethodArgumentNotValidException, InvalidTokenException
	// 401 LockedException, DisabledException
	@PostMapping(value = Endpoints.REFRESH_TOKEN_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<StandardResponse<AuthTokens>> refresh(@Valid @RequestBody RefreshTokenRequestDto refreshTokenRequest) {
		AuthTokens authTokens = authenticationService.refreshToken(refreshTokenRequest.refreshToken());
		StandardResponse<AuthTokens> response = new StandardResponse<>("Refresh successful", authTokens, HttpStatus.OK);
		return ResponseEntity.status(HttpStatus.OK).body(response);
	}
}