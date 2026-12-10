package com.project.postllmservice.global.security;

import com.project.postllmservice.global.response.ApiResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

// 인증에 실패했을 때 ApiResponse로 넘김
@Component
public class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();

    private final JsonMapper jsonMapper;

    public ApiAuthenticationEntryPoint(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        bearerEntryPoint.commence(request, response, authException); // 기존 Spring Security 처리에 맡겨 HTTP 상태 코드와 WWW-Authenticate 헤더를 설정

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        //ApiResponse를 JSON으로 변환해 응답 본문에 쓴다
        ApiResponse<Void> body = new ApiResponse<>(
                false,
                "인증이 필요합니다.",
                null
        );

        jsonMapper.writeValue(response.getOutputStream(), body);
    }
}
