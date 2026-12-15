package com.project.postllmservice.domain.auth;

import com.project.postllmservice.domain.auth.dto.LoginResult;
import com.project.postllmservice.domain.auth.email.EmailVerificationMailer;
import com.project.postllmservice.domain.auth.email.EmailVerificationService;
import com.project.postllmservice.domain.auth.refresh.RefreshTokenService;
import com.project.postllmservice.domain.auth.refresh.dto.RefreshTokenIssueResult;
import org.apache.coyote.Response;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.dto.AuthResponse;
import com.project.postllmservice.global.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@RestController 
@RequiredArgsConstructor 
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;
    private final EmailVerificationMailer emailVerificationMailer;
    private final RefreshTokenService refreshTokenService;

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
//        서비스에서 두 토큰을 받음
        LoginResult result = authService.loginUser(requestDTO);
        RefreshTokenIssueResult refreshToken = result.refreshToken();

//        원본 리프레쉬 토큰으로 쿠키를 만듦
        Duration maxAge = Duration.between(Instant.now(), refreshToken.expiresAt());

        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken.rawToken())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();

        AuthResponse.LoginDTO body = new AuthResponse.LoginDTO(result.accessToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new ApiResponse<>(true, "로그인 성공", body));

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

    // 재발급 요청 헤더에 넣을 CSRF 토큰을 내려준다.
    @GetMapping("/auth/csrf")
    public ResponseEntity<CsrfToken> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(csrfToken);
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<ApiResponse<AuthResponse.LoginDTO>> refresh(
            @CookieValue(name = "refresh_token", required = false) String rawToken
    ) {
        LoginResult result = refreshTokenService.rotate(rawToken);
        RefreshTokenIssueResult refreshToken = result.refreshToken();

        Duration maxAge = Duration.between(Instant.now(), refreshToken.expiresAt());

        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken.rawToken())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();

        AuthResponse.LoginDTO body = new AuthResponse.LoginDTO(result.accessToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new ApiResponse<>(true, "토큰 재발급 성공", body));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<ApiResponse<Void>> logout (
            @CookieValue(name = "refresh_token", required = false) String rawToken
    ) {
        refreshTokenService.revokeSession(rawToken);

        ResponseCookie expiredCookie = ResponseCookie.from("refresh_token", "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .body(new ApiResponse<Void>(true, "로그아웃 성공", null));
    }
}
