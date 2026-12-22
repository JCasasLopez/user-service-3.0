package dev.jcasaslopez.user.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.dto.UserRequestDto;
import dev.jcasaslopez.user.entity.NotificationOutbox;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.exception.UsernameAlreadyTakenException;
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
	private final String accountConfirmationPath;

	public AccountService(UserRepository userRepository, 
			OutboxRepository outboxRepository, 
			UserMapper userMapper,
			TokenService tokenService, 
			PasswordEncoder passwordEncoder,
			@Value("${frontend.url}") String frontEndUrl,
			@Value("${frontend.paths.account-confirmation}") String accountConfirmationPath) {
		this.userRepository = userRepository;
		this.outboxRepository = outboxRepository;
		this.userMapper = userMapper;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
		this.frontEndUrl = frontEndUrl;
		this.accountConfirmationPath = accountConfirmationPath;
	}

	@Transactional
	public void initiateRegistration(UserRequestDto user) {
		// Encoded before any check so that all paths take the same time,
		// preventing attackers from detecting existing emails by response time
		String encodedPassword = passwordEncoder.encode(user.password());

		Optional<User> existingUser = userRepository.findByEmail(user.email());

		// Same username and email: the owner of the account is registering again
		boolean isOwnAccount = existingUser.isPresent()
				&& existingUser.get().getUsername().equals(user.username());

		// A username taken by another account gets the same response whether the email is registered or not
		if (userRepository.existsByUsername(user.username()) && !isOwnAccount) {
			throw new UsernameAlreadyTakenException("Username already taken: " + user.username());
		}

		// Already registered email: the flow depends on whether the account is active or pending
		if (existingUser.isPresent()) {
			handleExistingEmail(existingUser.get());
			return;
		}

		registerNewUser(user, encodedPassword);
	}
	
	@Transactional
	public void confirm(String token) {
		// No explicit save() for user and token: they are managed, changes are flushed on commit.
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
	
	@Scheduled(fixedRate = 24, timeUnit = TimeUnit.HOURS)
	@Transactional
	public void deleteExpiredPendingUsers() {
		List<User> expiredPendingUsers = userRepository.findExpiredPendingUsers(AccountStatus.PENDING_CONFIRMATION,
				TokenPurpose.ACCOUNT_CONFIRMATION, LocalDateTime.now());
		userRepository.deleteAll(expiredPendingUsers);
	}
	
	// Helpers

	private void handleExistingEmail(User existingUser) {
		// Pending account: resend the confirmation, ignoring the new registration data
		if (existingUser.getAccountStatus() == AccountStatus.PENDING_CONFIRMATION) {
			tokenService.revokeActive(existingUser, TokenPurpose.ACCOUNT_CONFIRMATION);
			sendConfirmationEmail(existingUser);
			log.info("Confirmation email resent for user {}", existingUser.getUsername());
		} else {
			notifyEmailAlreadyExists(existingUser.getEmail());
			log.info("Registration attempted with the email of user {}", existingUser.getUsername());
		}
	}

	private void registerNewUser(UserRequestDto user, String encodedPassword) {
		User userEntity = userMapper.toEntity(user, encodedPassword);
		userRepository.save(userEntity);
		sendConfirmationEmail(userEntity);
		log.info("Registration initiated for user {}", userEntity.getUsername());
	}

	private void sendConfirmationEmail(User user) {
		String token = tokenService.issue(user, TokenPurpose.ACCOUNT_CONFIRMATION);
		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.VERIFY_EMAIL.getSubject(),
				buildVerificationMessage(token),
				user.getEmail());
		outboxRepository.save(notification);
	}

	private void notifyEmailAlreadyExists(String email) {
		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.REGISTRATION_ATTEMPT.getSubject(),
				NotificationType.REGISTRATION_ATTEMPT.getMessageText(),
				email);
		outboxRepository.save(notification);
	}

	private String buildVerificationMessage(String token) {
		String link = frontEndUrl + accountConfirmationPath + "?token=" + token;
		return NotificationType.VERIFY_EMAIL.getMessageText().formatted(link);
	}

}