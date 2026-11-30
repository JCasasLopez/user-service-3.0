package dev.jcasaslopez.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.jcasaslopez.classroom.shared.dto.StandardResponse;
import dev.jcasaslopez.user.dto.ConfirmAccountRequest;
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.service.AccountService;
import dev.jcasaslopez.user.utilities.Endpoints;
import jakarta.validation.Valid;

@Validated
@RestController
public class AccountController {
	
	private final AccountService accountService;
	
	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}

	// 202 Registration request accepted (same response whether the email exists or not)
	// 400 MethodArgumentNotValidException, HttpMessageNotReadableException
	// 409 DataIntegrityViolationException, UsernameAlreadyTakenException
	@PostMapping(value = Endpoints.REGISTRATION_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<StandardResponse<Void>> register(@Valid @RequestBody UserRequestDto user) {
		accountService.initiateRegistration(user);
		StandardResponse<Void> response = new StandardResponse<>(
				"Check your email to complete the registration", null, HttpStatus.ACCEPTED);
		return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
	}
	
	// 200 Account confirmed
	// 400 MethodArgumentNotValidException, HttpMessageNotReadableException, InvalidTokenException, ObjectOptimisticLockingFailureException
	@PostMapping(value = Endpoints.ACCOUNT_CONFIRMATION_PATH)
	public ResponseEntity<StandardResponse<Void>> confirmAccount(@Valid @RequestBody ConfirmAccountRequest request) {
		accountService.confirm(request.token());
		StandardResponse<Void> response = new StandardResponse<>("Account confirmed successfully", null, HttpStatus.OK);
		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
