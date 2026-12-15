package com.project.postllmservice.domain.auth.refresh.dto;

import java.time.Instant;

public record RefreshTokenIssueResult(String rawToken, Instant expiresAt) {}
