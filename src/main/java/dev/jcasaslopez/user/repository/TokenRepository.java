package dev.jcasaslopez.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.jcasaslopez.user.entity.Token;

public interface TokenRepository extends JpaRepository<Token, Long> {

}
