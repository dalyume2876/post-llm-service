package com.project.postllmservice.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenService;
import com.project.postllmservice.domain.auth.refresh.dto.RefreshTokenIssueResult;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.domain.user.UserRole;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.global.security.jwt.JwtTokenProvider;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserRepository users;
    @Mock private JwtTokenProvider tokens;
    @Mock private EmailVerificationService emailVerification;
    @Mock private RefreshTokenService refreshTokens;

    // Real BCrypt; no database connection or real JWT issuance in these unit tests.
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(passwords, users, tokens, emailVerification, refreshTokens);
    }

    private AuthRequest.SignUpDTO signUpRequest() {
        return new AuthRequest.SignUpDTO(
            "tester", "Pass123!", "nickname", "test@example.com", "profile", "123456");
    }

    private User existingUser() {
        User user = signUpRequest().toEntity(passwords.encode("Pass123!"));
        user.setId(7L);
        return user;
    }

    @Test
    @DisplayName("회원가입은 요청 정보를 유지하고 비밀번호를 BCrypt로 해싱해 저장한다")
    void signUpStoresHashedPasswordAndProfile() {
        var request = signUpRequest();
        when(emailVerification.verifyAndConsume(request.email(), request.verificationCode())).thenReturn(true);
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.signUp(request);

        var captured = ArgumentCaptor.forClass(User.class);
        var signupOrder = inOrder(emailVerification, users);
        signupOrder.verify(emailVerification).verifyAndConsume(request.email(), request.verificationCode());
        signupOrder.verify(users).save(captured.capture());
        User saved = captured.getValue();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getUserId()).isEqualTo(request.userId());
        assertThat(saved.getNickname()).isEqualTo(request.nickname());
        assertThat(saved.getEmail()).isEqualTo(request.email());
        assertThat(saved.getProfile()).isEqualTo(request.profile());
        assertThat(saved.getPassword()).isNotEqualTo(request.password());
        assertThat(passwords.matches(request.password(), saved.getPassword())).isTrue();
        assertThat(response.userId()).isEqualTo(saved.getUserId());
        assertThat(response.nickname()).isEqualTo(saved.getNickname());
        verifyNoInteractions(tokens);
    }

    @Test
    void signUpRejectsInvalidVerificationWithoutSaving() {
        var request = signUpRequest();
        doThrow(new BusinessException(ErrorCode.INVALID_EMAIL_VERIFICATION))
                .when(emailVerification).verifyAndConsume(request.email(), request.verificationCode());

        assertError(() -> service.signUp(request), ErrorCode.INVALID_EMAIL_VERIFICATION);
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("중복 아이디로 회원가입하면 저장하지 않는다")
    void signUpRejectsDuplicateUserId() {
        when(users.findByUserId("tester")).thenReturn(Optional.of(existingUser()));
        assertError(() -> service.signUp(signUpRequest()), ErrorCode.DUPLICATE_USER_ID);
        verify(users, never()).save(any());
        verifyNoInteractions(tokens);
    }

    @Test
    @DisplayName("중복 이메일로 회원가입하면 저장하지 않는다")
    void signUpRejectsDuplicateEmail() {
        when(users.findByEmail("test@example.com")).thenReturn(Optional.of(existingUser()));
        assertError(() -> service.signUp(signUpRequest()), ErrorCode.DUPLICATE_EMAIL);
        verify(users, never()).save(any());
        verifyNoInteractions(tokens);
    }

    @Test
    @DisplayName("로그인 성공 시 회원 PK와 저장된 역할로 토큰을 발급한다")
    void loginReturnsTokenForDatabaseId() {
        User admin = existingUser();
        admin.setUserRole(UserRole.ADMIN);
        when(users.findByUserId("tester")).thenReturn(Optional.of(admin));
        when(tokens.createAccessToken(7L, UserRole.ADMIN)).thenReturn("access-token");
        var refreshToken = new RefreshTokenIssueResult("refresh-token", Instant.EPOCH);
        when(refreshTokens.issue(admin)).thenReturn(refreshToken);
        var response = service.loginUser(new AuthRequest.LoginDTO("tester", "Pass123!"));
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo(refreshToken);
        verify(tokens).createAccessToken(7L, UserRole.ADMIN);
        verify(refreshTokens).issue(admin);
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("없는 아이디로 로그인하면 토큰을 발급하지 않는다")
    void loginRejectsMissingUser() {
        assertError(() -> service.loginUser(new AuthRequest.LoginDTO("missing", "Pass123!")),
            ErrorCode.INVALID_CREDENTIALS);
        verifyNoInteractions(tokens, refreshTokens);
    }

    @Test
    @DisplayName("잘못된 비밀번호로 로그인하면 토큰을 발급하지 않는다")
    void loginRejectsWrongPassword() {
        when(users.findByUserId("tester")).thenReturn(Optional.of(existingUser()));
        assertError(() -> service.loginUser(new AuthRequest.LoginDTO("tester", "Wrong123!")),
            ErrorCode.INVALID_CREDENTIALS);
        verifyNoInteractions(tokens, refreshTokens);
    }

    @Test
    @DisplayName("가입에서 저장한 BCrypt 해시로 로그인할 수 있다")
    void registeredPasswordCanBeUsedToLogIn() {
        var request = signUpRequest();
        when(emailVerification.verifyAndConsume(request.email(), request.verificationCode())).thenReturn(true);
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.signUp(request);
        var captured = ArgumentCaptor.forClass(User.class);
        verify(users).save(captured.capture());
        User registered = captured.getValue();
        assertThat(registered.getUserRole()).isEqualTo(UserRole.USER);
        registered.setId(23L);
        when(users.findByUserId("tester")).thenReturn(Optional.of(registered));
        when(tokens.createAccessToken(23L, UserRole.USER)).thenReturn("registered-user-token");

        var response = service.loginUser(new AuthRequest.LoginDTO("tester", "Pass123!"));

        assertThat(response.accessToken()).isEqualTo("registered-user-token");
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
