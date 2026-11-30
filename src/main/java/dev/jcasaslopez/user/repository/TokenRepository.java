package dev.jcasaslopez.user.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;

public interface TokenRepository extends JpaRepository<Token, Long> {
	
	Optional<Token> findByTokenHash(String hash);
	List<Token> findAllByUser(User user);
	
	// Revokes the active tokens of a purpose, so only the most recently sent link stays valid.
	// We bump the version by hand because this query doesn't do it on its own. That way, if someone 
	// confirms with the old link at the same moment, the confirmation fails instead of going through.
	@Modifying
	@Query("""
			UPDATE Token t
			SET t.usedAt = :now, t.version = t.version + 1
			WHERE t.user = :user
			  AND t.purpose = :purpose
			  AND t.usedAt IS NULL
			""")
	int revokeActiveTokens(@Param("user") User user,
			@Param("purpose") TokenPurpose purpose,
			@Param("now") LocalDateTime now);

}
