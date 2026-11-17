package dev.jcasaslopez.user.entity;

import java.time.LocalDate;

import dev.jcasaslopez.user.enums.AccountStatus;
import dev.jcasaslopez.user.enums.RoleName;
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

	public User(String username, String password, String fullName, String email, LocalDate dateOfBirth) {
		this.username = username;
		this.password = password;
		this.fullName = fullName;
		this.email = email;
		this.dateOfBirth = dateOfBirth;
		
		// New accounts get a regular user role and an active status by default.
		// Role upgrades and status changes (blocked, suspended) are done through the setters.
		this.role = RoleName.ROLE_USER;
		this.accountStatus = AccountStatus.ACTIVE;
	}

	public User() {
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

	public void setPassword(String password) {
		this.password = password;
	}

	public void setRole(RoleName role) {
		this.role = role;
	}

	public void setAccountStatus(AccountStatus accountStatus) {
		this.accountStatus = accountStatus;
	}
	
}