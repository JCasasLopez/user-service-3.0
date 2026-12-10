package dev.jcasaslopez.user.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "tokens")
public class Token {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long idToken;

	// SHA-256 hex digest: always 64 chars
	@Column(nullable = false, unique = true, updatable = false, length = 64)
	private String tokenHash;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idUser", nullable = false, updatable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User user;

	@Column(nullable = false, updatable = false)
	@Enumerated(EnumType.STRING)
	private TokenPurpose purpose;

	@Column(nullable = false, updatable = false)
	private LocalDateTime expiresAt;

	private LocalDateTime usedAt;
	
	@Version
	private Long version;

	public Token(String tokenHash, User user, TokenPurpose purpose, LocalDateTime expiresAt) {
		this.tokenHash = tokenHash;
		this.user = user;
		this.purpose = purpose;
		this.expiresAt = expiresAt;
	}

	protected Token() {
	}
	
	public User getUser() {
		return user;
	}

	public TokenPurpose getPurpose() {
		return purpose;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public LocalDateTime getUsedAt() {
		return usedAt;
	}

	public void markAsUsed(LocalDateTime now) {
		if (usedAt != null) {
			throw new IllegalStateException("Token has already been used");
		}
		usedAt = now;
	}

	public boolean isValid(LocalDateTime now) {
		return usedAt == null && now.isBefore(expiresAt);
	}

}