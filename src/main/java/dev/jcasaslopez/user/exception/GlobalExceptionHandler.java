package dev.jcasaslopez.user.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import dev.jcasaslopez.classroom.shared.dto.StandardResponse;

@ControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({InvalidTokenException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<StandardResponse<Void>> handleInvalidToken(RuntimeException ex) {
        log.warn("Token rejected: {}", ex.getClass().getSimpleName());
        return error(HttpStatus.BAD_REQUEST, "Invalid or expired token");
    }


	private ResponseEntity<StandardResponse<Void>> error(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new StandardResponse<>(message, null, status));
	}

}
