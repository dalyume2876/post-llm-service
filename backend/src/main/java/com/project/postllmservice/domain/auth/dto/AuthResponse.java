package com.project.postllmservice.domain.auth.dto;

public final class AuthResponse {
    private AuthResponse() {}

    public record SignUpResponseDTO(String userId, String nickname) {}

    public record LoginDTO(String accessToken) {}
}
