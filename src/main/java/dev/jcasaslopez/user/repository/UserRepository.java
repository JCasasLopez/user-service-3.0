package dev.jcasaslopez.user.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.User;
import dev.jcasaslopez.user.enums.AccountStatus;

public interface UserRepository extends JpaRepository<User, Integer> {

	// Used by our UserDetailsService implementation to authenticate users.
	Optional<User> findByUsername(String username);
	Optional<User> findByEmail(String email);
	boolean existsByEmail(String email);
	boolean existsByUsername(String username);
	
	@Query("""
	        SELECT u FROM User u
	        WHERE u.accountStatus = :pendingStatus
	        AND NOT EXISTS (
	            SELECT 1 FROM Token t
	            WHERE t.user = u
	              AND t.purpose = :purpose
	              AND t.usedAt IS NULL
	              AND t.expiresAt > :now
	        )
	        """)
	List<User> findExpiredPendingUsers(
	        @Param("pendingStatus") AccountStatus pendingStatus,
	        @Param("purpose") TokenPurpose purpose,
	        @Param("now") LocalDateTime now
	);

}