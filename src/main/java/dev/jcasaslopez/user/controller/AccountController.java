package dev.jcasaslopez.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;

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

	// 201 Registration initiated
	// 400 MethodArgumentNotValidException, HttpMessageNotReadableException
	// 409 DataIntegrityViolationException
	@PostMapping(value = Endpoints.REGISTRATION_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<StandardResponse<Void>> register(@Valid @RequestBody UserRequestDto user) throws JsonProcessingException{
		accountService.initiateRegistration(user);
		StandardResponse<Void> response = new StandardResponse<>("Token sent to the user to verify email", null, HttpStatus.CREATED);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
