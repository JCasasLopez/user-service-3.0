package dev.jcasaslopez.user.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import dev.jcasaslopez.classroom.shared.dto.AuthResponse;
import dev.jcasaslopez.classroom.shared.dto.UserInfo;
import dev.jcasaslopez.classroom.shared.enums.AuthStatus;
import dev.jcasaslopez.classroom.shared.handler.StandardResponseHandler;
import dev.jcasaslopez.classroom.shared.security.JwtService;
import dev.jcasaslopez.user.utilities.Endpoints;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AuthenticationFilter extends OncePerRequestFilter {
	
	private final JwtService jwtService;
	private final StandardResponseHandler standardResponseHandler;
	
	public AuthenticationFilter(JwtService jwtService, StandardResponseHandler standardResponseHandler) {
		this.jwtService = jwtService;
		this.standardResponseHandler = standardResponseHandler;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String authHeader = request.getHeader("Authorization");
		AuthResponse validationResult = jwtService.validateJwt(authHeader);
		
		AuthStatus status = validationResult.authStatus();
		if (status != AuthStatus.AUTHENTICATED) {
			standardResponseHandler.handleResponse(
					response,
					HttpStatus.UNAUTHORIZED,
					"Authentication failed",
					status
					);
			return;
		}
		
		UserInfo userInfo = validationResult.userInfo();

		var authorities = List.of(new SimpleGrantedAuthority(userInfo.role().name()));
		var authentication = new UsernamePasswordAuthenticationToken(userInfo.idUser(), null, authorities);

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);

		filterChain.doFilter(request, response);
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return 
				path.startsWith("/public/") || 
				path.startsWith(Endpoints.SWAGGER_UI_PATH) || 
				path.startsWith(Endpoints.API_DOCS_PATH);
	}

}