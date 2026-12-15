package com.project.postllmservice.domain.auth.dto;

import com.project.postllmservice.domain.auth.refresh.dto.RefreshTokenIssueResult;

public record LoginResult(
        String accessToken,
        RefreshTokenIssueResult refreshToken
) { }
