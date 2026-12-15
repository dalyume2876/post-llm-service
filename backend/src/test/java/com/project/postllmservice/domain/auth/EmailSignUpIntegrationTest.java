package com.project.postllmservice.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenRepository;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class EmailSignUpIntegrationTest {

    @Autowired private AuthService authService;
    @Autowired private EmailVerificationService emailVerification;
    @Autowired private UserRepository users;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository refreshTokens;

    @Test
    void incorrectAttemptsPersistAndBlockTheCorrectCodeAfterFiveFailures() {
        String email = "locked-signup@example.test";
        String correctCode = emailVerification.issueCode(email);
        String wrongCode = correctCode.equals("000000") ? "000001" : "000000";

        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThatThrownBy(() -> authService.signUp(request("locked-signup", email, wrongCode)))
                    .isInstanceOf(BusinessException.class);
            assertThat(jdbc.queryForObject(
                    "select failed_attempts from email_verification where email = ?", Integer.class, email))
                    .isEqualTo(attempt);
        }

        assertError(() -> authService.signUp(request("locked-signup", email, correctCode)),
                ErrorCode.INVALID_EMAIL_VERIFICATION);
        assertThat(users.findByEmail(email)).isEmpty();
    }

    @Test
    void incorrectCodeUsesVerificationErrorRatherThanResendError() {
        String email = "wrong-code@example.test";
        String correctCode = emailVerification.issueCode(email);
        String wrongCode = correctCode.equals("000000") ? "000001" : "000000";

        assertError(() -> authService.signUp(request("wrong-code", email, wrongCode)),
                ErrorCode.INVALID_EMAIL_VERIFICATION);
    }

    @Test
    void validCodeIsConsumedAndTheNewMemberCanLogIn() throws Exception {
        String email = "valid-signup@example.test";
        String userId = "valid-signup";
        String code = emailVerification.issueCode(email);

        assertThat(authService.signUp(request(userId, email, code)).userId()).isEqualTo(userId);
        assertThat(jdbc.queryForObject(
                "select count(*) from email_verification where email = ? and consume_at is not null",
                Long.class, email)).isEqualTo(1L);
        Instant beforeLogin = Instant.now();
        var response = mvc.perform(post("/sign-in").secure(true)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"valid-signup","password":"Pass123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").doesNotHaveJsonPath())
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().secure("refresh_token", true))
                .andExpect(cookie().sameSite("refresh_token", "Lax"))
                .andExpect(cookie().path("refresh_token", "/"))
                .andReturn().getResponse();
        Instant afterLogin = Instant.now();

        var refreshCookie = response.getCookie("refresh_token");
        assertThat(refreshCookie).isNotNull();
        String rawToken = refreshCookie.getValue();
        assertThat(Base64.getUrlDecoder().decode(rawToken)).hasSize(32);
        Duration ttl = Duration.ofDays(7);
        assertThat(refreshCookie.getMaxAge()).isBetween(
                (int) ttl.minus(Duration.between(beforeLogin, afterLogin)).getSeconds(),
                (int) ttl.getSeconds());
        assertThat(response.getContentAsString()).doesNotContain(rawToken);

        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        var stored = refreshTokens.findByTokenHash(hash).orElseThrow();
        assertThat(stored.getUser().getId()).isEqualTo(users.findByUserId(userId).orElseThrow().getId());
        assertThat(stored.getFamilyId()).isNotNull();
        assertThat(stored.getExpiresAt()).isBetween(beforeLogin.plus(ttl), afterLogin.plus(ttl));
        assertThat(stored.getUsedAt()).isNull();
        assertThat(stored.getRevokedAt()).isNull();
        assertThat(refreshTokens.findByTokenHash(rawToken)).isEmpty();
    }

    @Test
    void immediateResendIsRejected() {
        String email = "resend@example.test";
        emailVerification.issueCode(email);

        assertError(() -> emailVerification.issueCode(email), ErrorCode.EMAIL_VERIFICATION_RESEND_TOO_SOON);
    }

    private AuthRequest.SignUpDTO request(String userId, String email, String code) {
        return new AuthRequest.SignUpDTO(userId, "Pass123!", "tester", email, null, code);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
