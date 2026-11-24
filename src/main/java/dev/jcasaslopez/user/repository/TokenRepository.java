package dev.jcasaslopez.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.jcasaslopez.user.entity.Token;
import dev.jcasaslopez.user.entity.User;

public interface TokenRepository extends JpaRepository<Token, Long> {
	
	Optional<Token> findByTokenHash(String hash);
	Optional<Token> findByUser(User user);

}
