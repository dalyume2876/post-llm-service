package com.project.postllmservice.global.security.jwt;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration 
public class JwtConfig {
    // 비밀키를 읽고 jwt 생성 검증 도구 준비
    
    @Bean 
    public SecretKey jwtSecretKey(@Value("${jwt.secret}") String secret) { 
        
        // 환경변수에 저장한 비밀키를 자바객체로 변환
        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT 비밀키는 최소 32바이트여야합니다.");
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean 
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) { //비밀키로 JWT에 서명해서 발급
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean 
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) { // 같은 비밀키로 JWT에 서명 검증
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
            .macAlgorithm(MacAlgorithm.HS256).build();
    }
}
