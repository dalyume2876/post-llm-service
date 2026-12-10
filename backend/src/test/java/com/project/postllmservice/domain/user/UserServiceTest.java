package com.project.postllmservice.domain.user;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.domain.user.dto.UserRequest;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    UserRepository repository;
    final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, passwords);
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
    void updateAllowsOwnEmailAndHashesNewPassword() {
        User user = user(7L, "a@example.com");
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        when(repository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        UserRequest.UpdateDTO request = new UserRequest.UpdateDTO(
            "changed", user.getEmail(), "NewPass123!", "new profile");
        assertThat(service.updateUser(7L, request).nickname()).isEqualTo("changed");
        assertThat(user.getEmail()).isEqualTo("a@example.com");
        assertThat(passwords.matches("NewPass123!", user.getPassword())).isTrue();
    }

    @Test
    void updateRejectsAnotherUsersEmailWithoutChangingEntity() {
        User user = user(7L, "a@example.com");
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        when(repository.findByEmail("other@example.com")).thenReturn(Optional.of(user(8L, "other@example.com")));
        UserRequest.UpdateDTO request = new UserRequest.UpdateDTO(
            "changed", "other@example.com", "NewPass123!", null);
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
