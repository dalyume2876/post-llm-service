package com.project.postllmservice.domain.auth.dto;

import com.project.postllmservice.domain.user.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthRequest {
    private AuthRequest() {}

    public record LoginDTO(
        @NotBlank(message = "아이디를 입력하세요.")
        String userId,
        @NotBlank(message = "비밀번호를 입력하세요.")
        String password
    ) {}

    public record SignUpDTO(
        @NotBlank(message = "아이디를 입력하세요.")
        String userId,

        @NotBlank(message = "비밀번호를 입력하세요.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[$@$!%*#?&])[A-Za-z\\d$@$!%*#?&]{8,16}$")
        String password,

        @NotBlank(message = "이름을 입력하세요.")
        String nickname,

        @NotBlank(message = "이메일을 입력해주세요.")
        @Email(message = "이메일 형식으로 작성해주세요.")
        String email,

        String profile,

        @NotBlank(message = "이메일 인증 코드를 입력해주세요.")
        @Pattern(regexp = "[0-9]{6}", message = "인증 코드는 숫자 6자리여야 합니다.")
        String verificationCode
    ) {
        public User toEntity(String encodedPassword) {
            return User.builder()
                    .userId(userId)
                    .password(encodedPassword)
                    .nickname(nickname)
                    .email(email)
                    .profile(profile)
                    .build();
        }
    }

    public record EmailVerificationDTO(
            @NotBlank(message = "이메일을 입력해주세요.")
            @Email(message = "이메일 형식으로 작성해주세요.")
            @Size(max = 50, message = "이메일은 50자 이하여야 합니다.")
            String email
    ) {}
}
