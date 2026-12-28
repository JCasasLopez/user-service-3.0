package dev.jcasaslopez.user.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import dev.jcasaslopez.user.utilities.Endpoints;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
	
	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
	    return config.getAuthenticationManager();
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(
						"/swagger-ui.html",
						"/swagger-ui/**",
						"/v3/api-docs/**"
				).permitAll()
				.requestMatchers(HttpMethod.POST,
						Endpoints.REGISTRATION_PATH,
						Endpoints.ACCOUNT_CONFIRMATION_PATH,
						Endpoints.PASSWORD_RESET_PATH,
						Endpoints.PASSWORD_RESET_CONFIRM_PATH,
						Endpoints.LOGIN_PATH,
						Endpoints.LOGOUT_PATH,
						Endpoints.REFRESH_TOKEN_PATH
						).permitAll()
				.anyRequest().authenticated()
			);
		return http.build();
	}
}