package dev.jcasaslopez.user.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.exception.InvalidTokenException;
import dev.jcasaslopez.user.repository.TokenRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenService {

	private static final Logger log = LoggerFactory.getLogger(TokenService.class);
	private static final SecureRandom RANDOM = new SecureRandom();
	private final TokenRepository tokenRepository;

	public TokenService(TokenRepository tokenRepository) {
		this.tokenRepository = tokenRepository;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public String issue(User user, TokenPurpose purpose) {
		String rawToken = generateToken();
		LocalDateTime expiresAt = LocalDateTime.now().plus(purpose.timeToLive());
		
		tokenRepository.save(new Token(hash(rawToken), user, purpose, expiresAt));
		log.info("Issued {} token for user {}", purpose, user.getIdUser());

		return rawToken;
	}
	
	@Transactional(propagation = Propagation.MANDATORY)
	public void revokeActive(User user, TokenPurpose purpose) {
		LocalDateTime now = LocalDateTime.now();
		tokenRepository.findAllByUserAndPurposeAndUsedAtIsNull(user, purpose).forEach(t -> t.markAsUsed(now));
		log.info("Revoked {} tokens for user {}", purpose, user.getIdUser());
	}
	
	@Transactional(propagation = Propagation.MANDATORY, noRollbackFor = InvalidTokenException.class)
	public User verify(String rawToken, TokenPurpose purpose) {
		LocalDateTime now = LocalDateTime.now();
		Token token = tokenRepository.findByTokenHash(hash(rawToken))
				.filter(t -> t.getPurpose() == purpose)
				.filter(t -> t.isValid(now))
				.orElseThrow(() -> new InvalidTokenException("Invalid token"));
		
		token.markAsUsed(now);
		log.info("Verified {} token for user {}", purpose, token.getUser().getIdUser());

		return token.getUser();
	}

	private String generateToken() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 not available", e);
		}
	}

}