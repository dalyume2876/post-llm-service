package com.project.postllmservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.project.postllmservice.common.response.ApiResponse;
import com.project.postllmservice.dto.request.LoginUserRequestDTO;
import com.project.postllmservice.dto.request.RegisterUserRequestDTO;
import com.project.postllmservice.dto.response.LoginUserResponseDTO;
import com.project.postllmservice.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequiredArgsConstructor 
public class AuthController {

    private final UserService userService;

    @PostMapping("/sign-up")
    public ResponseEntity<ApiResponse<Void>> signUp(@RequestBody @Valid RegisterUserRequestDTO dto) {   
        userService.addUser(dto);

        ApiResponse<Void> response = new ApiResponse<>(true, "회원가입 성공", null);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/sign-in")
    public ResponseEntity<ApiResponse<LoginUserResponseDTO>> login (
        @RequestBody @Valid LoginUserRequestDTO requestDTO
    ){
        LoginUserResponseDTO result = userService.loginUser(requestDTO);

        return ResponseEntity.ok(new ApiResponse<>(true, "로그인 성공", result));

    }

    @GetMapping("/auth/me")
    public ResponseEntity<ApiResponse<String>> me(
        //Spring security가 인증 성공한 JWT 정보를 매개변수로 넘겨줌
        @AuthenticationPrincipal Jwt jwt 
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "인증 성공", jwt.getSubject()));
    }
}
