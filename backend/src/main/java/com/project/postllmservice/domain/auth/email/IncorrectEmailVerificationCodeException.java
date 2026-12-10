package com.project.postllmservice.domain.auth.email;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

public class IncorrectEmailVerificationCodeException extends BusinessException {
    public IncorrectEmailVerificationCodeException() {
        super(ErrorCode.INVALID_EMAIL_VERIFICATION);
    }
}
