package com.project.postllmservice.domain.auth.refresh;

import com.project.postllmservice.domain.auth.dto.LoginResult;
import com.project.postllmservice.domain.auth.refresh.dto.RefreshTokenIssueResult;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.global.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenService {

    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7); // 토큰 유지기간?

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom random = new SecureRandom();
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public RefreshTokenIssueResult issue(User user) {
        byte[] randomBytes = new byte[32];
        random.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plus(REFRESH_TOKEN_TTL);

        RefreshToken refreshToken = new RefreshToken(
                hash(rawToken),
                user,
                UUID.randomUUID(),
                expiresAt
        );

        refreshTokenRepository.save(refreshToken);

        return new RefreshTokenIssueResult(rawToken, expiresAt);

    }

    public String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch  (NoSuchAlgorithmException e) {
            throw new IllegalStateException("리프레시 토큰 해시를 만들 수 없습니다.", e);
        }
    }

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            noRollbackFor = InvalidRefreshTokenException.class
    )
    public LoginResult rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        String tokenHash = hash(rawToken);

        Long userId = refreshTokenRepository.findUserIdByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        RefreshToken current = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        Instant now = Instant.now();

        if (current.isExpired(now) || current.getRevokedAt() != null) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        if (current.getUsedAt() != null) {
            refreshTokenRepository
                    .findAllByFamilyIdAndRevokedAtIsNull(current.getFamilyId())
                    .forEach(token -> token.revoke(now));

            throw new InvalidRefreshTokenException();
        }

        byte[] randomBytes = new byte[32];
        random.nextBytes(randomBytes);
        String nextRawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        Instant expiresAt = current.getExpiresAt();
        RefreshToken next = new RefreshToken(
                hash(nextRawToken),
                user,
                current.getFamilyId(),
                expiresAt
        );

        current.markUsed(now);
        refreshTokenRepository.save(next);

        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(),
                user.getUserRole()
        );

        return new LoginResult(
                accessToken,
                new RefreshTokenIssueResult(nextRawToken, expiresAt)
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void revokeSession(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hash(rawToken);

        Long userId = refreshTokenRepository.findUserIdByTokenHash(tokenHash).orElse(null);

        if (userId == null || userRepository.findByIdForUpdate(userId).isEmpty()) {
            return;
        }

        RefreshToken current = refreshTokenRepository.findByTokenHash(tokenHash).orElse(null);

        Instant now = Instant.now();
        if (current == null || current.isExpired(now)) {
            return;
        }

        refreshTokenRepository.findAllByFamilyIdAndRevokedAtIsNull(current.getFamilyId())
                .forEach(token -> token.revoke(now));
    }

}
