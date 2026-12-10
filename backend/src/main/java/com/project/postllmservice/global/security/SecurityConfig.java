package com.project.postllmservice.global.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration //Spring 설정 클래스임을 선언
@EnableWebSecurity 
public class SecurityConfig {
    // SecurityConfig의 역할
    // URL 접근권한, 보안설정

    @Bean // 반환한 객체를 스프링 컨테이너에 등록
    // SecurityFilterChain : 접근 제어설정. 회원가입, 게시글 조회는 비로그인에서도 허용 나머지는 인증을 요구함.
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        // csrf : 사용자가 로그인한 상태를 악용해, 사용자가 의도하지 않은 요청을 보내도록 만드는 공격
        // 그걸 보완하는게 http.csrf의 역할임. 
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/sign-up", "/sign-in", "/auth/email-verifications").permitAll()
                .requestMatchers(HttpMethod.GET, "/post", "/post/**").permitAll()
                .anyRequest().authenticated()
        )
        .oauth2ResourceServer(oauth2 -> {
            oauth2.jwt(Customizer.withDefaults());
        });

        return http.build();
    }

    @Bean 
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
