package com.project.postllmservice.global.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.postllmservice.domain.user.UserRole;
import com.project.postllmservice.global.security.jwt.JwtConfig;
import com.project.postllmservice.global.security.jwt.JwtTokenProvider;

@WebMvcTest(JwtRoleAuthorizationTest.AdminTestController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class,
        ApiAuthenticationEntryPoint.class, ApiAccessDeniedHandler.class,
        JwtRoleAuthorizationTest.AdminTestController.class})
class JwtRoleAuthorizationTest {

    private static final String ADMIN_PATH = "/admin/test-role";

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> java.util.Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Autowired private MockMvc mvc;
    @Autowired private JwtTokenProvider tokens;

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {
        mvc.perform(get(ADMIN_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("""
                        {"success":false,"message":"인증이 필요합니다.","data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void invalidBearerTokenUsesTheSameUnauthorizedBody() throws Exception {
        mvc.perform(get(ADMIN_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE,
                        containsString("invalid_token")))
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("""
                        {"success":false,"message":"인증이 필요합니다.","data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void userTokenCannotAccessAdminRoute() throws Exception {
        String token = tokens.createAccessToken(1L, UserRole.USER);
        mvc.perform(get(ADMIN_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("""
                        {"success":false,"message":"접근 권한이 없습니다.","data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void adminTokenCanAccessAdminRoute() throws Exception {
        String token = tokens.createAccessToken(2L, UserRole.ADMIN);
        mvc.perform(get(ADMIN_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("admin access"));
    }

    @TestComponent
    @RestController
    static class AdminTestController {

        @GetMapping(ADMIN_PATH)
        String checkAccess() {
            return "admin access";
        }
    }
}
