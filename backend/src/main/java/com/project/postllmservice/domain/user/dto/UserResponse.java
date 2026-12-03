package com.project.postllmservice.domain.user.dto;

import com.project.postllmservice.domain.user.User;

public final class UserResponse {
    private UserResponse() {}

    public record DetailDTO(
        Long id, String userId, String nickname, String email, String profile
    ) {
        public DetailDTO(User user) {
            this(user.getId(), user.getUserId(), user.getNickname(), user.getEmail(), user.getProfile());
        }
    }
}
