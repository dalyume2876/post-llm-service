package com.project.postllmservice.domain.auth;

import com.project.postllmservice.domain.auth.dto.LoginResult;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import com.project.postllmservice.domain.auth.email.IncorrectEmailVerificationCodeException;
import com.project.postllmservice.domain.auth.refresh.RefreshToken;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenService;
import com.project.postllmservice.domain.auth.refresh.dto.RefreshTokenIssueResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.dto.AuthResponse;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.global.security.jwt.JwtTokenProvider;

import lombok.RequiredArgsConstructor;

@Service 
@Transactional (readOnly = true)
@RequiredArgsConstructor 
public class AuthService {

    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    // PasswordEncoder 빈을 호출
    private final JwtTokenProvider jwtTokenProvider;
    private final EmailVerificationService emailVerificationService;
    private final RefreshTokenService refreshTokenService;

    @Transactional (
            rollbackFor = Exception.class,
            noRollbackFor = IncorrectEmailVerificationCodeException.class
    )
    public AuthResponse.SignUpResponseDTO signUp(AuthRequest.SignUpDTO requestDTO) {
        // 이메일 검사
        userRepository.findByEmail(requestDTO.email()).ifPresent(u -> {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        });

        // UserId 검사.
        userRepository.findByUserId(requestDTO.userId()).ifPresent(u -> {
            throw new BusinessException(ErrorCode.DUPLICATE_USER_ID);
        });

        String encodedPassword = passwordEncoder.encode(requestDTO.password());

//        이메일 인증
        boolean verified = emailVerificationService.verifyAndConsume(
                requestDTO.email(),
                requestDTO.verificationCode()
        );

        if (!verified) {
            throw new IncorrectEmailVerificationCodeException();
        }

        User user = requestDTO.toEntity(encodedPassword);
        User savedUser = userRepository.save(user);

        return new AuthResponse.SignUpResponseDTO(
                savedUser.getUserId(),
                savedUser.getNickname()
        );
    }

    @Transactional
    public LoginResult loginUser(AuthRequest.LoginDTO requestDTO) {
        // id검사
        User user = userRepository.findByUserId(requestDTO.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(requestDTO.password(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(),
                user.getUserRole()
        );
        RefreshTokenIssueResult refreshToken = refreshTokenService.issue(user);

        return new LoginResult(accessToken, refreshToken);
    }
}
