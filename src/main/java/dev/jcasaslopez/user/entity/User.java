package dev.jcasaslopez.user.entity;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import dev.jcasaslopez.classroom.shared.enums.RoleName;
import dev.jcasaslopez.user.enums.AccountStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idUser;

	@Column(nullable = false, unique = true, updatable = false, length = 20)
	private String username;

	@Column(nullable = false, length = 100)
	private String password;

	@Column(nullable = false, updatable = false, length = 30)
	private String fullName;

	@Column(nullable = false, unique = true, updatable = false, length = 254)
	private String email;

	@Column(nullable = false, updatable = false)
	private LocalDate dateOfBirth;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private RoleName role;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private AccountStatus accountStatus;

	@Column(nullable = false)
	private int failedLoginAttempts;

	private LocalDateTime lockedUntil;
	private LocalDateTime lastFailedLoginAttemptAt;

	public User(String username, String password, String fullName, String email, LocalDate dateOfBirth) {
		this.username = username;
		this.password = password;
		this.fullName = fullName;
		this.email = email;
		this.dateOfBirth = dateOfBirth;

		// New accounts get a regular user role and stay pending until the email address is confirmed.
		// Role upgrades and status changes (blocked, suspended) are done through the setters.
		this.role = RoleName.ROLE_USER;
		this.accountStatus = AccountStatus.PENDING_CONFIRMATION;
		this.failedLoginAttempts = 0;
		this.lockedUntil = null;
		this.lastFailedLoginAttemptAt = null;
	}

	protected User() {
	}

	public Integer getIdUser() {
		return idUser;
	}

	public String getUsername() {
		return username;
	}

	public String getPassword() {
		return password;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public LocalDate getDateOfBirth() {
		return dateOfBirth;
	}

	public RoleName getRole() {
		return role;
	}

	public AccountStatus getAccountStatus() {
		return accountStatus;
	}

	public int getFailedLoginAttempts() {
		return failedLoginAttempts;
	}

	public LocalDateTime getLockedUntil() {
		return lockedUntil;
	}
	
	public void setRole(RoleName role) {
		this.role = role;
	}
	
	// Returns true only when this failed attempt causes the account to be locked.
	public boolean registerFailedLogin(int maxAttempts, Duration lockDuration, Duration resetFailedAttemptsAfter, 
			LocalDateTime now) {
		if (isLocked(now)) {
			return false;
		}
		
		// A previous lock has already expired or the time set in application.properties (24h by default)
		// has elapsed: start counting from scratch.
		if (lockedUntil != null || shouldResetFailedAttempts(resetFailedAttemptsAfter, now)) {
			resetFailedLoginAttempts();
		}
		
		this.lastFailedLoginAttemptAt = now;
		failedLoginAttempts++;
		
		if (failedLoginAttempts >= maxAttempts) {
			lockedUntil = now.plus(lockDuration);
			return true;
		}
		return false;
	}
	
	private boolean shouldResetFailedAttempts(Duration resetFailedAttemptsAfter, LocalDateTime now) {
		// It will only be null before the first failed attempt takes place.
		if(lastFailedLoginAttemptAt == null) {
			return false;
		}
		LocalDateTime failedAttemptsExpireAt = lastFailedLoginAttemptAt.plus(resetFailedAttemptsAfter);
		return now.isAfter(failedAttemptsExpireAt);
	}

	public boolean isLocked(LocalDateTime now) {
		return lockedUntil != null && now.isBefore(lockedUntil);
	}

	public void resetFailedLoginAttempts() {
		failedLoginAttempts = 0;
		lockedUntil = null;
	}

	public void confirm() {
		if (accountStatus != AccountStatus.PENDING_CONFIRMATION) {
			throw new IllegalStateException("Only accounts pending confirmation can be confirmed");
		}
		accountStatus = AccountStatus.ACTIVE;
	}
	
	public void block() {
		if (accountStatus != AccountStatus.ACTIVE) {
			throw new IllegalStateException("Only active accounts can be blocked");
		}
		accountStatus = AccountStatus.BLOCKED;
	}
	
	public void unblock() {
		if (accountStatus != AccountStatus.BLOCKED) {
			throw new IllegalStateException("Only blocked accounts can be unblocked");
		}
		accountStatus = AccountStatus.ACTIVE;
	}
	
	public void suspendPermanently() {
		if (accountStatus == AccountStatus.PERMANENTLY_SUSPENDED) {
			throw new IllegalStateException("The account is already permanently suspended");
		}
		accountStatus = AccountStatus.PERMANENTLY_SUSPENDED;
	}
	
	public void changePassword(String newEncodedPassword) {
		password = newEncodedPassword;
	}

}