package dev.jcasaslopez.user.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="notification_outbox")
public class NotificationOutbox {
	
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Long idNotification;
	
	@Column(nullable = false, updatable = false)
	private String subject;
	
	@Column(columnDefinition = "TEXT", nullable = false, updatable = false)
	private String message;
	
	@Column(nullable = false, updatable = false, length = 254)
	private String emailAddress;
	
	@Column(nullable = false, updatable = false)
	private LocalDateTime timestamp;

	public NotificationOutbox(String subject, String message, String emailAddress) {
		this.subject = subject;
		this.message = message;
		this.emailAddress = emailAddress;
		this.timestamp = LocalDateTime.now();
	}

	protected NotificationOutbox() {
	}

	public Long getIdNotification() {
		return idNotification;
	}

	public String getSubject() {
		return subject;
	}

	public String getMessage() {
		return message;
	}

	public String getEmailAddress() {
		return emailAddress;
	}

	public LocalDateTime getTimestamp() {
		return timestamp;
	}

}
