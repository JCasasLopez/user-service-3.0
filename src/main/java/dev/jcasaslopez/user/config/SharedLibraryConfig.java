package dev.jcasaslopez.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.jcasaslopez.classroom.shared.handler.StandardResponseHandler;
import dev.jcasaslopez.classroom.shared.security.JwtGenerator;
import dev.jcasaslopez.classroom.shared.security.JwtService;


@Configuration
public class SharedLibraryConfig {

    @Bean
    JwtGenerator jwtGenerator(@Value("${jwt.secretKey}") String secret) {
        return new JwtGenerator(secret);
    }

    @Bean
    JwtService jwtService(@Value("${jwt.secretKey}") String secret) {
        return new JwtService(secret);
    }
    
    @Bean
    StandardResponseHandler standardResponseHandler() {
        return new StandardResponseHandler();
    }
}