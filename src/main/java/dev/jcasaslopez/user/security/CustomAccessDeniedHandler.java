package dev.jcasaslopez.user.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import dev.jcasaslopez.classroom.shared.handler.StandardResponseHandler;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

	private static final Logger log = LoggerFactory.getLogger(CustomAccessDeniedHandler.class);

	private final StandardResponseHandler standardResponseHandler;

	public CustomAccessDeniedHandler(StandardResponseHandler standardResponseHandler) {
		this.standardResponseHandler = standardResponseHandler;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException, ServletException {
		log.debug("Forbidden request: {} {}", request.getMethod(), request.getRequestURI());

		standardResponseHandler.handleResponse(
				response, 
				HttpStatus.FORBIDDEN, 
				"Access denied: the user does not have the required role to access this resource", 
				null);
	}
}