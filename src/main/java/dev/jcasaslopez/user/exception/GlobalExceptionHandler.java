package dev.jcasaslopez.user.exception;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import dev.jcasaslopez.classroom.shared.dto.StandardResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<StandardResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						FieldError::getField,
						error -> Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value"),
						(first, second) -> first));
		log.debug("Validation failed: {}", errors.keySet());
		return ResponseEntity.badRequest()
				.body(new StandardResponse<>("Validation failed", errors, HttpStatus.BAD_REQUEST));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<StandardResponse<Void>> handleMalformedBody(HttpMessageNotReadableException ex) {
		log.debug("Malformed request body: {}", ex.getMostSpecificCause().getMessage());
		return error(HttpStatus.BAD_REQUEST, "Malformed request body");
	}

	@ExceptionHandler({InvalidTokenException.class, ObjectOptimisticLockingFailureException.class})
	public ResponseEntity<StandardResponse<Void>> handleInvalidToken(RuntimeException ex) {
		log.warn("Token rejected: {}", ex.getClass().getSimpleName());
		return error(HttpStatus.BAD_REQUEST, "Invalid or expired token");
	}
	
	@ExceptionHandler({BadCredentialsException.class, LockedException.class})
	public ResponseEntity<StandardResponse<Void>> handleFailedLogin(AuthenticationException ex) {
		log.warn("Login rejected: {}", ex.getClass().getSimpleName());
		return error(HttpStatus.UNAUTHORIZED, "Invalid username or password");
	}

	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<StandardResponse<Void>> handleDisabledAccount(DisabledException ex) {
		log.warn("Login rejected: account not active");
		return error(HttpStatus.UNAUTHORIZED, "Account is not active");
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<StandardResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
		log.info("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
		return error(HttpStatus.CONFLICT, "Username or email already exists");
	}

	@ExceptionHandler(UsernameAlreadyTakenException.class)
	public ResponseEntity<StandardResponse<Void>> handleUsernameAlreadyTaken(UsernameAlreadyTakenException ex) {
		log.info("Username already taken: {}", ex.getMessage());
		return error(HttpStatus.CONFLICT, "Username already taken");
	}
	
	@ExceptionHandler(Exception.class)
	public ResponseEntity<StandardResponse<Void>> handleUnexpected(Exception ex) {
		// Spring's own exceptions (405, 415, 404...) carry their status: keep it instead of turning them into 500.
		if (ex instanceof ErrorResponse errorResponse) {
			HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
			return error(status, status.getReasonPhrase());
		}
		log.error("Unexpected error", ex);
		return error(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
	}

	private ResponseEntity<StandardResponse<Void>> error(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new StandardResponse<>(message, null, status));
	}
}
