package dev.jcasaslopez.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.jcasaslopez.classroom.shared.dto.StandardResponse;
import dev.jcasaslopez.user.dto.PasswordResetRequestDto;
import dev.jcasaslopez.user.dto.PasswordResetConfirmRequestDto;
import dev.jcasaslopez.user.service.PasswordService;
import dev.jcasaslopez.user.utilities.Endpoints;
import jakarta.validation.Valid;

@RestController
public class PasswordController {

	private final PasswordService passwordService;

	public PasswordController(PasswordService passwordService) {
		this.passwordService = passwordService;
	}

	// 202 Password reset request accepted (same response whether the email exists or not)
	// 400 MethodArgumentNotValidException, HttpMessageNotReadableException
	@PostMapping(value = Endpoints.PASSWORD_RESET_PATH)
	public ResponseEntity<StandardResponse<Void>> resetPassword(@Valid @RequestBody PasswordResetRequestDto request){
		passwordService.initiatePasswordReset(request.email());
		StandardResponse<Void> response = new StandardResponse<>("Check your email to complete the password reset", null, HttpStatus.ACCEPTED);
		return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
	}
	
	// 200 Password reset confirmed
	// 400 MethodArgumentNotValidException, HttpMessageNotReadableException, InvalidTokenException, ObjectOptimisticLockingFailureException
	@PostMapping(value = Endpoints.PASSWORD_RESET_CONFIRM_PATH)
	public ResponseEntity<StandardResponse<Void>> confirmResetPassword(@Valid @RequestBody PasswordResetConfirmRequestDto request){
		passwordService.confirmPasswordReset(request.token(), request.newPassword());
		StandardResponse<Void> response = new StandardResponse<>("Password reset successfully", null, HttpStatus.OK);
		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}