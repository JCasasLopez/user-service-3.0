package dev.jcasaslopez.user.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.classroom.shared.security.JwtGenerator;
import dev.jcasaslopez.user.dto.AuthTokens;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.exception.InvalidTokenException;
import dev.jcasaslopez.user.repository.UserRepository;
import dev.jcasaslopez.user.security.CustomUserDetails;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
public class AuthenticationService {

	private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

	private final AuthenticationManager authenticationManager;
	private final UserRepository userRepository;
	private final TokenService tokenService;
	private final int maxFailedAttempts;
	private final Duration lockDuration;
	private final Duration resetFailedAttemptsAfter;
	private final JwtGenerator jwtGenerator;
	private final EntityManager entityManager;
	
	public AuthenticationService(AuthenticationManager authenticationManager, 
			UserRepository userRepository,
			TokenService tokenService,  
			@Value("${security.login.max-failed-attempts}") int maxFailedAttempts, 
			@Value("${security.login.lock-duration}") Duration lockDuration, 
			@Value("${security.login.reset-failed-attempts-after}") Duration resetFailedAttemptsAfter,
			JwtGenerator jwtGenerator,
			EntityManager entityManager) {
		this.authenticationManager = authenticationManager;
		this.userRepository = userRepository;
		this.tokenService = tokenService;
		this.maxFailedAttempts = maxFailedAttempts;
		this.lockDuration = lockDuration;
		this.resetFailedAttemptsAfter = resetFailedAttemptsAfter;
		this.jwtGenerator = jwtGenerator;
		this.entityManager = entityManager;
	}

	// noRollbackFor: the failed attempt must be persisted even though the exception is re-thrown.
	@Transactional(noRollbackFor = BadCredentialsException.class)
	public AuthTokens login(String username, String password) {
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(username, password));
		} catch (BadCredentialsException ex) {
			registerFailedLogin(username);
			throw ex;
		}

		User user = ((CustomUserDetails) authentication.getPrincipal()).getUser();
		user.resetFailedLoginAttempts();

		log.info("User {} logged in", username);
		
		return issueAuthTokens(user);
	}
	
	@Transactional
	public void logout(String refreshToken) {
		try {
			tokenService.verify(refreshToken, TokenPurpose.REFRESH);
		} catch (InvalidTokenException e) {
			// Logout is idempotent: an invalid token means there is nothing to revoke
		}
	}
	
	// No rollback for LockedException and DisabledException, so the token is still marked as used
	// in TokenService even if the account check fails.	
	@Transactional(noRollbackFor = {LockedException.class, DisabledException.class})
	public AuthTokens refreshToken(String refreshToken) {
		User user = tokenService.verify(refreshToken, TokenPurpose.REFRESH);
		
		// This public end-point bypasses Spring Security account checks, so only active, 
		// unlocked accounts get new tokens.
		if(user.isLocked(LocalDateTime.now())) {
			throw new LockedException("User's account is locked");
		}
		
		if(user.getAccountStatus() != AccountStatus.ACTIVE) {
			throw new DisabledException("User's account is not active");	
		}
		
		return issueAuthTokens(user);
	}

	// Unknown usernames also raise BadCredentialsException: nothing to count in that case.
	private void registerFailedLogin(String username) {
		userRepository.findByUsername(username).ifPresent(user -> {
		    entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
			boolean locked = user.registerFailedLogin(maxFailedAttempts, lockDuration, resetFailedAttemptsAfter,
					LocalDateTime.now());			
			log.warn("Failed login for user {}", username);
			if (locked) {
				log.warn("Account {} locked until {}", username, user.getLockedUntil());
			}
		});
	}
	
	private AuthTokens issueAuthTokens(User user) {
		String accessToken = jwtGenerator.generate(
				user.getIdUser(),
				user.getEmail(),
				List.of(user.getRole().name()),
				TokenPurpose.ACCESS.timeToLive());

		return new AuthTokens(accessToken, tokenService.issue(user, TokenPurpose.REFRESH));
	}
}