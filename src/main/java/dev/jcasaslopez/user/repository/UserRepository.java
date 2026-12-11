package dev.jcasaslopez.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.jcasaslopez.user.entity.User;

public interface UserRepository extends JpaRepository<User, Integer> {

	// Used by our UserDetailsService implementation to authenticate users.
	Optional<User> findByUsername(String username);
	Optional<User> findByEmail(String email);
	boolean existsByEmail(String email);
	boolean existsByUsername(String username);
}