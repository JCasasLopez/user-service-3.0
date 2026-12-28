package dev.jcasaslopez.user.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import dev.jcasaslopez.classroom.shared.handler.StandardResponseHandler;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {
	
	private static final Logger log = LoggerFactory.getLogger(CustomAuthenticationEntryPoint.class);
	
	private final StandardResponseHandler standardResponseHandler;
	
	public CustomAuthenticationEntryPoint(StandardResponseHandler standardResponseHandler) {
		this.standardResponseHandler = standardResponseHandler;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {
		log.debug("Unauthorized request: {} {}", request.getMethod(), request.getRequestURI());
		
		standardResponseHandler.handleResponse(
				response, 
				HttpStatus.UNAUTHORIZED, 
				"Authentication required: invalid or missing token", 
				null);
	}
}