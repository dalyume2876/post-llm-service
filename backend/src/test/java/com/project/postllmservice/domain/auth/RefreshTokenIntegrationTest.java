package com.project.postllmservice.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.project.postllmservice.domain.auth.refresh.InvalidRefreshTokenException;
import com.project.postllmservice.domain.auth.refresh.RefreshToken;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenRepository;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenService;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

@SpringBootTest
@ActiveProfiles("h2")
class RefreshTokenIntegrationTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Test
    void reusingRotatedTokenCommitsRevocationForTheWholeFamily() {
        String userId = "refresh_" + UUID.randomUUID().toString().substring(0, 12);
        User user = users.save(User.builder()
                .userId(userId)
                .password("unused-in-refresh-test")
                .nickname("refresh tester")
                .email(userId + "@example.test")
                .build());

        String originalToken = refreshTokenService.issue(user).rawToken();
        String rotatedToken = refreshTokenService.rotate(originalToken).refreshToken().rawToken();

        RefreshToken original = findStoredToken(originalToken);
        RefreshToken rotated = findStoredToken(rotatedToken);
        assertThat(original.getUsedAt()).isNotNull();
        assertThat(rotated.getFamilyId()).isEqualTo(original.getFamilyId());
        assertThat(rotated.getRevokedAt()).isNull();

        assertThatThrownBy(() -> refreshTokenService.rotate(originalToken))
                .isInstanceOf(InvalidRefreshTokenException.class);

        // 서비스 트랜잭션이 끝난 뒤 DB에서 폐기 시각을 다시 읽는다.
        assertThat(findStoredToken(originalToken).getRevokedAt()).isNotNull();
        assertThat(findStoredToken(rotatedToken).getRevokedAt()).isNotNull();

        assertThatThrownBy(() -> refreshTokenService.rotate(rotatedToken))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN));
    }

    private RefreshToken findStoredToken(String rawToken) {
        return refreshTokens.findByTokenHash(refreshTokenService.hash(rawToken)).orElseThrow();
    }
}
