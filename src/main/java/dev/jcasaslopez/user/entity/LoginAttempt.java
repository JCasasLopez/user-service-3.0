package dev.jcasaslopez.user.entity;

import java.time.LocalDateTime;

import dev.jcasaslopez.user.enums.LoginFailureReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="login_attempts")
public class LoginAttempt {
	
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Long idLoginAttempt;
	
	@Column(nullable = false, updatable = false)
	private Integer idUser;
	
	@Column(nullable = false, updatable = false)
	private LocalDateTime timestamp;
	
	@Column(nullable = false, updatable = false)
	private boolean successful;
	
	@Column(updatable = false)
	@Enumerated(EnumType.STRING)
	private LoginFailureReason loginFailureReason;

	public LoginAttempt(Integer idUser, boolean successful, LoginFailureReason loginFailureReason) {
		this.idUser = idUser;
		this.timestamp = LocalDateTime.now();
		this.successful = successful;
		this.loginFailureReason = loginFailureReason;
	}

	public LoginAttempt() {
	}

	public Long getIdLoginAttempt() {
		return idLoginAttempt;
	}

	public Integer getIdUser() {
		return idUser;
	}

	public LocalDateTime getTimestamp() {
		return timestamp;
	}

	public boolean isSuccessful() {
		return successful;
	}

	public LoginFailureReason getLoginFailureReason() {
		return loginFailureReason;
	}

}
