package dev.jcasaslopez.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;
import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;

public interface TokenRepository extends JpaRepository<Token, Long> {
	
	Optional<Token> findByTokenHash(String hash);
	List<Token> findAllByUser(User user);
	List<Token> findAllByUserAndPurposeAndUsedAtIsNull(User user, TokenPurpose purpose);
	
}
