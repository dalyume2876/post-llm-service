package com.project.postllmservice.domain.auth;

import com.project.postllmservice.domain.auth.email.EmailVerificationMailer;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.dto.AuthResponse;
import com.project.postllmservice.global.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequiredArgsConstructor 
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;
    private final EmailVerificationMailer emailVerificationMailer;

    @PostMapping("/sign-up")
    public ResponseEntity<ApiResponse<AuthResponse.SignUpResponseDTO>> signUp(@RequestBody @Valid AuthRequest.SignUpDTO dto) {
        AuthResponse.SignUpResponseDTO signUpResponseDTO = authService.signUp(dto);

        ApiResponse<AuthResponse.SignUpResponseDTO> response = new ApiResponse<>(true, "회원가입 성공", signUpResponseDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/sign-in")
    public ResponseEntity<ApiResponse<AuthResponse.LoginDTO>> login (
        @RequestBody @Valid AuthRequest.LoginDTO requestDTO
    ){
        AuthResponse.LoginDTO result = authService.loginUser(requestDTO);

        return ResponseEntity.ok(new ApiResponse<>(true, "로그인 성공", result));

    }

    @GetMapping("/auth/me")
    public ResponseEntity<ApiResponse<String>> me(
        //Spring security가 인증 성공한 JWT 정보를 매개변수로 넘겨줌
        @AuthenticationPrincipal Jwt jwt 
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "인증 성공", jwt.getSubject()));
    }

    @PostMapping("/auth/email-verifications")
    public ResponseEntity<ApiResponse<Void>> requestEmailVerification (
            @Valid @RequestBody AuthRequest.EmailVerificationDTO request
    ) {
        String email = request.email();

        String code = emailVerificationService.issueCode(email);
        emailVerificationMailer.sendCode(email, code);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "인증코드 발송 완료", null)
        );
    }
}
