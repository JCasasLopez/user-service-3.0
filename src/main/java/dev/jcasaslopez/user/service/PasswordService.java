package dev.jcasaslopez.user.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.jcasaslopez.classroom.shared.enums.NotificationType;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.NotificationOutbox;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.repository.OutboxRepository;
import dev.jcasaslopez.user.repository.UserRepository;
import jakarta.transaction.Transactional;

@Service
public class PasswordService {

	private static final Logger log = LoggerFactory.getLogger(PasswordService.class);

	private final UserRepository userRepository;
	private final OutboxRepository outboxRepository;
	private final TokenService tokenService;
	private final PasswordEncoder passwordEncoder;
	private final String frontEndUrl;
	private final String accountConfirmationPath;
	private final String passwordResetPath;

	public PasswordService(UserRepository userRepository,
			OutboxRepository outboxRepository,
			TokenService tokenService,
			PasswordEncoder passwordEncoder,
			@Value("${frontend.url}") String frontEndUrl,
			@Value("${frontend.paths.account-confirmation}") String accountConfirmationPath,
			@Value("${frontend.paths.password-reset}") String passwordResetPath) {
		this.userRepository = userRepository;
		this.outboxRepository = outboxRepository;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
		this.frontEndUrl = frontEndUrl;
		this.accountConfirmationPath = accountConfirmationPath;
		this.passwordResetPath = passwordResetPath;
	}

	@Transactional
	public void initiatePasswordReset(String email) {
		Optional<User> optionalUser = userRepository.findByEmail(email);
		if (optionalUser.isEmpty()) {
			log.debug("Password reset requested for a non-existent email");
			return;
		}

		User user = optionalUser.get();

		// Pending account: resend the confirmation instead of the reset
		if (user.getAccountStatus() == AccountStatus.PENDING_CONFIRMATION) {
			resendConfirmationEmail(user);
			log.info("Password reset requested for pending user {}, confirmation email resent", user.getUsername());
			return;
		}

		tokenService.revokeActive(user, TokenPurpose.PASSWORD_RESET);
		sendPasswordResetEmail(user);
		log.info("Password reset initiated for user {}", user.getUsername());
	}
	
	@Transactional
	public void confirmPasswordReset(String token, String newPassword) {
		// No explicit save() for user and token: they are managed, changes are flushed on commit.
		// If valid, verify() marks the token as used.
		User user = tokenService.verify(token, TokenPurpose.PASSWORD_RESET);
		
		user.changePassword(passwordEncoder.encode(newPassword));
		
		// Revoke refresh tokens so sessions opened with the old password cannot be renewed.
		tokenService.revokeActive(user, TokenPurpose.REFRESH);
				
		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.RESET_PASSWORD.getSubject(),
				NotificationType.RESET_PASSWORD.getMessageText(),
				user.getEmail());
		outboxRepository.save(notification);

		log.info("Password reset confirmed for user {}", user.getUsername());
	}

	// Helpers

	private void resendConfirmationEmail(User user) {
		tokenService.revokeActive(user, TokenPurpose.ACCOUNT_CONFIRMATION);
		sendConfirmationEmail(user);
	}

	private void sendConfirmationEmail(User user) {
		String token = tokenService.issue(user, TokenPurpose.ACCOUNT_CONFIRMATION);
		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.VERIFY_EMAIL.getSubject(),
				NotificationType.VERIFY_EMAIL.getMessageText().formatted(buildLink(accountConfirmationPath, token)),
				user.getEmail());
		outboxRepository.save(notification);
	}

	private void sendPasswordResetEmail(User user) {
		String token = tokenService.issue(user, TokenPurpose.PASSWORD_RESET);
		NotificationOutbox notification = new NotificationOutbox(
				NotificationType.FORGOT_PASSWORD.getSubject(),
				NotificationType.FORGOT_PASSWORD.getMessageText().formatted(buildLink(passwordResetPath, token)),
				user.getEmail());
		outboxRepository.save(notification);
	}

	private String buildLink(String path, String token) {
		return frontEndUrl + path + "?token=" + token;
	}
}