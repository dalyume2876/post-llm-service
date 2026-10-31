package com.project.postllmservice.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.project.postllmservice.common.exception.BusinessException;
import com.project.postllmservice.common.exception.ErrorCode;
import com.project.postllmservice.dto.request.*;
import com.project.postllmservice.entity.User;
import com.project.postllmservice.repository.UserJpaRepository;
import com.project.postllmservice.security.jwt.JwtTokenProvider;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserJpaRepository repository;
    @Mock JwtTokenProvider tokens;
    final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, passwords, tokens);
    }

    private User user(Long id, String email) {
        return User.builder().id(id).userId("tester").nickname("name")
            .email(email).password(passwords.encode("Pass123!" )).profile("profile").build();
    }

    private void assertError(Runnable action, ErrorCode code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(code));
    }

    @Test
    void registrationStoresHashedPassword() {
        RegisterUserRequestDTO request = new RegisterUserRequestDTO();
        request.setUserId("tester"); request.setPassword("Pass123!");
        request.setNickname("name"); request.setEmail("test@example.com");
        service.addUser(request);
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repository).save(saved.capture());
        assertThat(passwords.matches("Pass123!", saved.getValue().getPassword())).isTrue();
        assertThat(saved.getValue().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void registrationRejectsDuplicateId() {
        RegisterUserRequestDTO request = new RegisterUserRequestDTO();
        request.setUserId("tester"); request.setPassword("Pass123!");
        when(repository.findByUserId("tester")).thenReturn(Optional.of(user(1L, "a@example.com")));
        assertError(() -> service.addUser(request), ErrorCode.DUPLICATE_USER_ID);
        verify(repository, never()).save(any());
    }

    @Test
    void loginIssuesTokenForDatabaseId() {
        when(repository.findByUserId("tester")).thenReturn(Optional.of(user(7L, "a@example.com")));
        when(tokens.createAccessToken(7L)).thenReturn("access-token");
        assertThat(service.loginUser(new LoginUserRequestDTO("tester", "Pass123!")).accessToken())
            .isEqualTo("access-token");
    }

    @Test
    void wrongPasswordDoesNotIssueToken() {
        when(repository.findByUserId("tester")).thenReturn(Optional.of(user(7L, "a@example.com")));
        assertError(() -> service.loginUser(new LoginUserRequestDTO("tester", "wrong")), ErrorCode.INVALID_CREDENTIALS);
        verifyNoInteractions(tokens);
    }

    @Test
    void missingLoginUserDoesNotIssueToken() {
        assertError(() -> service.loginUser(new LoginUserRequestDTO("missing", "Pass123!")), ErrorCode.INVALID_CREDENTIALS);
        verifyNoInteractions(tokens);
    }

    @Test
    void updateAllowsOwnEmailAndHashesNewPassword() {
        User user = user(7L, "a@example.com");
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        when(repository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        UpdateUserInfoRequestDTO request = UpdateUserInfoRequestDTO.builder()
            .nickname("changed").email(user.getEmail()).password("NewPass123!").profile("new profile").build();
        assertThat(service.updateUser(7L, request).getNickname()).isEqualTo("changed");
        assertThat(user.getEmail()).isEqualTo("a@example.com");
        assertThat(passwords.matches("NewPass123!", user.getPassword())).isTrue();
    }

    @Test
    void updateRejectsAnotherUsersEmailWithoutChangingEntity() {
        User user = user(7L, "a@example.com");
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        when(repository.findByEmail("other@example.com")).thenReturn(Optional.of(user(8L, "other@example.com")));
        UpdateUserInfoRequestDTO request = UpdateUserInfoRequestDTO.builder()
            .nickname("changed").email("other@example.com").password("NewPass123!").build();
        assertError(() -> service.updateUser(7L, request), ErrorCode.DUPLICATE_EMAIL);
        assertThat(user.getNickname()).isEqualTo("name");
    }

    @Test
    void deleteLoadsExistingUser() {
        User user = user(7L, "a@example.com");
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        service.deleteUser(7L);
        verify(repository).delete(user);
    }

    @Test
    void missingUserIsNotDeleted() {
        assertError(() -> service.deleteUser(99L), ErrorCode.USER_NOT_FOUND);
        verify(repository, never()).delete(any());
    }
}
