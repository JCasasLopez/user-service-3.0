package dev.jcasaslopez.user.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.entity.NotificationOutbox;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.mapper.UserMapper;
import dev.jcasaslopez.user.repository.OutboxRepository;
import dev.jcasaslopez.user.repository.UserRepository;
import jakarta.transaction.Transactional;

@Service
public class AccountService {

	private static final Logger log = LoggerFactory.getLogger(AccountService.class);

	private final UserRepository userRepository;
	private final OutboxRepository outboxRepository;
	private final UserMapper userMapper;
	private final TokenService tokenService;
	private final PasswordEncoder passwordEncoder;
	private final String frontEndUrl;

	public AccountService(UserRepository userRepository, OutboxRepository outboxRepository, UserMapper userMapper,
			TokenService tokenService, PasswordEncoder passwordEncoder,
			@Value("${frontend.url}") String frontEndUrl) {
		this.userRepository = userRepository;
		this.outboxRepository = outboxRepository;
		this.userMapper = userMapper;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
		this.frontEndUrl = frontEndUrl;
	}

	@Transactional
	public void initiateRegistration(UserRequestDto user) {
		User userEntity = userMapper.toEntity(user, passwordEncoder.encode(user.password()));
		userRepository.save(userEntity);

		String token = tokenService.issue(userEntity, TokenPurpose.ACCOUNT_CONFIRMATION);

		NotificationOutbox notification = new NotificationOutbox(
							NotificationType.VERIFY_EMAIL.getSubject(),
							buildVerificationMessage(token),
							user.email());
		outboxRepository.save(notification);

		log.info("Registration initiated for user {}", userEntity.getUsername());
	}
	
	@Transactional
	public void confirm(String token) {
		// No explicit save(): user and token are managed, changes are flushed on commit.
		
		// If valid, verify() marks the token as used.
		User user = tokenService.verify(token, TokenPurpose.ACCOUNT_CONFIRMATION);

		user.confirm();

		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.CREATE_ACCOUNT.getSubject(),
				NotificationType.CREATE_ACCOUNT.getMessageText(),
				user.getEmail());
		outboxRepository.save(notification);

		log.info("Account confirmed for user {}", user.getUsername());
	}

	private String buildVerificationMessage(String token) {
	    return NotificationType.VERIFY_EMAIL.getMessageText().formatted(frontEndUrl, token);
	}

}