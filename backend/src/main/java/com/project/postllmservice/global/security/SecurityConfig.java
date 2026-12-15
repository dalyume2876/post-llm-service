package com.project.postllmservice.global.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration //Spring 설정 클래스임을 선언
@EnableWebSecurity
public class SecurityConfig {
    // SecurityConfig의 역할
    // URL 접근권한, 보안설정

    @Bean // 반환한 객체를 스프링 컨테이너에 등록
    // SecurityFilterChain : 접근 제어설정. 회원가입, 게시글 조회는 비로그인에서도 허용 나머지는 인증을 요구함.
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ApiAuthenticationEntryPoint apiAuthenticationEntryPoint,
            ApiAccessDeniedHandler apiAccessDeniedHandler
    ) throws Exception {
        RequestMatcher refreshPost = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, "/auth/refresh");

        RequestMatcher logoutPost = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, "/auth/logout");

        RequestMatcher cookieAuthPost = new OrRequestMatcher(refreshPost, logoutPost);

        // csrf : 사용자가 로그인한 상태를 악용해, 사용자가 의도하지 않은 요청을 보내도록 만드는 공격
        // 그걸 보완하는게 http.csrf의 역할임. 
        http.csrf(
                        csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository())
                                .requireCsrfProtectionMatcher(cookieAuthPost))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(cookieAuthPost).permitAll()
                        // 액세스 JWT가 만료된 상태에서도 CSRF 토큰을 받을 수 있게 한다.
                        .requestMatchers(HttpMethod.GET, "/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/sign-up", "/sign-in", "/auth/email-verifications").permitAll()
                        .requestMatchers(HttpMethod.GET, "/post", "/post/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN") //ADMIN인 role만 접속 가능
                        .anyRequest().authenticated()
                )
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(apiAuthenticationEntryPoint)
                        .accessDeniedHandler(apiAccessDeniedHandler))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(apiAuthenticationEntryPoint)
                        .accessDeniedHandler(apiAccessDeniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();

//    요청에서 JWT가 검증되면 ROLE값을 읽고 앞에 ROLE_를 붙인다.
        jwtGrantedAuthoritiesConverter.setAuthoritiesClaimName("role");
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);

        return jwtAuthenticationConverter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
