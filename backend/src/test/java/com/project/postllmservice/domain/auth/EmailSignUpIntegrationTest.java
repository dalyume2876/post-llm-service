package com.project.postllmservice.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

@SpringBootTest
@ActiveProfiles("h2")
class EmailSignUpIntegrationTest {

    @Autowired private AuthService authService;
    @Autowired private EmailVerificationService emailVerification;
    @Autowired private UserRepository users;
    @Autowired private JdbcTemplate jdbc;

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
    void validCodeIsConsumedAndTheNewMemberCanLogIn() {
        String email = "valid-signup@example.test";
        String userId = "valid-signup";
        String code = emailVerification.issueCode(email);

        assertThat(authService.signUp(request(userId, email, code)).userId()).isEqualTo(userId);
        assertThat(jdbc.queryForObject(
                "select count(*) from email_verification where email = ? and consume_at is not null",
                Long.class, email)).isEqualTo(1L);
        assertThat(authService.loginUser(new AuthRequest.LoginDTO(userId, "Pass123!")).accessToken())
                .isNotBlank();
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
