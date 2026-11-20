package dev.jcasaslopez.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import dev.jcasaslopez.classroom.shared.security.GenerateJwt;
import dev.jcasaslopez.user.entity.User;

@Service
public class AccessTokenService {

	private final String base64SecretKey;

	public AccessTokenService(@Value("${jwt.secretKey}") String base64SecretKey) {
		this.base64SecretKey = base64SecretKey;
	}

	public String createAccessToken(User user) {
		GenerateJwt jwt = new GenerateJwt(base64SecretKey)
				.withIdUser(user.getIdUser())
				.withEmail(user.getEmail());

		switch (user.getRole()) {
			case ROLE_ADMIN -> jwt.withRoleAdmin();
			case ROLE_SUPERADMIN -> jwt.withRoleAdmin().withRoleSuperAdmin();
			default -> { }
		}

		return jwt.build();
	}

}