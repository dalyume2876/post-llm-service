package com.project.postllmservice.global.security.jwt;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.project.postllmservice.domain.user.UserRole;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public class JwtTokenProvider {
    private final JwtEncoder jwtEncoder;

    public String createAccessToken(Long userId, UserRole role) {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString()) // jwt에 사용자 pk 저장
                .claim("role", role.name())
                .issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.HOURS)) //발급 1시간 후 만료
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        //서명된 jwt생성
        return jwtEncoder.encode( 
            JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}
