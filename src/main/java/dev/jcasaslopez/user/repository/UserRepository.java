package dev.jcasaslopez.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import dev.jcasaslopez.user.entity.User;
import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Integer> {

	// Used by our UserDetailsService implementation to authenticate users.
	Optional<User> findByUsername(String username);

	// Locks the row so concurrent failed logins are counted one by one, not overwritten.
	// Separate from findByUsername() to keep the lock out of password verification.
	// Requires an active transaction.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<User> findForUpdateByUsername(String username);

	Optional<User> findByEmail(String email);
	
	boolean existsByEmail(String email);

	boolean existsByUsername(String username);
}