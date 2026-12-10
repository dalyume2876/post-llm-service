package com.project.postllmservice.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.auth.dto.AuthResponse;
import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.dto.PostResponse;
import com.project.postllmservice.domain.post.Post;
import com.project.postllmservice.domain.user.dto.UserRequest;
import com.project.postllmservice.domain.user.dto.UserResponse;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.global.response.ApiResponse;
import com.project.postllmservice.global.util.MyDateUtil;
import jakarta.validation.Validation;
import tools.jackson.databind.json.JsonMapper;

class DtoContractTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void requestsDeserializeExistingJsonFields() {
        var login = json.readValue("""
            {"userId":"tester","password":"Pass123!"}
            """, AuthRequest.LoginDTO.class);
        assertThat(login).isEqualTo(new AuthRequest.LoginDTO("tester", "Pass123!"));
        var signUp = json.readValue("""
            {"userId":"tester","password":"Pass123!","nickname":"name","email":"test@example.com","profile":null}
            """, AuthRequest.SignUpDTO.class);
        assertThat(signUp.toEntity("encoded").getPassword()).isEqualTo("encoded");
        assertThat(signUp.toEntity("encoded").getEmail()).isEqualTo("test@example.com");
        var user = json.readValue("""
            {"nickname":"new","email":"new@example.com","password":"NewPass123!","profile":"bio"}
            """, UserRequest.UpdateDTO.class);
        assertThat(user.nickname()).isEqualTo("new");
        var create = json.readValue("""
            {"postName":"title","postContent":"body"}
            """, PostRequest.CreateDTO.class);
        var update = json.readValue("""
            {"postName":"edited","postContent":"new body"}
            """, PostRequest.UpdateDTO.class);
        assertThat(create.postName()).isEqualTo("title");
        assertThat(update.postContent()).isEqualTo("new body");
    }

    @Test
    void recordsPreserveRequestValidation() {
        assertThat(invalidFields(new AuthRequest.LoginDTO(" ", "")))
            .containsExactlyInAnyOrder("userId", "password");
        assertThat(invalidFields(new AuthRequest.SignUpDTO("", "weak", "", "bad", null, "123456")))
            .containsExactlyInAnyOrder("userId", "password", "nickname", "email");
        assertThat(invalidFields(new UserRequest.UpdateDTO("", "bad", "weak", null)))
            .containsExactlyInAnyOrder("nickname", "email", "password");
        assertThat(invalidFields(new PostRequest.CreateDTO("x".repeat(51), null))).containsExactly("postName");
        assertThat(invalidFields(new PostRequest.UpdateDTO("", null))).containsExactly("postName");
        assertThat(invalidFields(new AuthRequest.SignUpDTO("tester", "Pass123!", "name", "test@example.com", null, "000042"))).isEmpty();
    }

    @Test
    void responsesPreserveJsonShapeAndEntityMapping() {
        User author = User.builder().id(7L).userId("tester").nickname("name")
            .email("test@example.com").password("not-for-response").profile("bio").build();
        Post post = Post.builder().id(42L).user(author).postName("title").postContent("body")
            .uploadedAt(Timestamp.valueOf("2026-01-01 10:00:00"))
            .updatedAt(Timestamp.valueOf("2026-01-02 11:00:00")).build();
        var detail = new PostResponse.DetailDTO(post);
        assertThat(detail.userId()).isEqualTo(7L);
        assertThat(detail.uploadedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUploadedAt()));
        assertThat(detail.updatedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUpdatedAt()));
        assertThat(json.readTree(json.writeValueAsString(detail))).isEqualTo(json.readTree("""
            {"postName":"title","postContent":"body","uploadedAt":"%s","updatedAt":"%s","userId":7,"nickname":"name","profile":"bio"}
            """.formatted(detail.uploadedAt(), detail.updatedAt())));
        var listItem = new PostResponse.ListDTO(post);
        assertThat(json.readTree(json.writeValueAsString(listItem))).isEqualTo(json.readTree("""
            {"postName":"title","postContent":"body","uploadedAt":"%s","updatedAt":"%s","nickname":"name"}
            """.formatted(listItem.uploadedAt(), listItem.updatedAt())));
        assertThat(json.readTree(json.writeValueAsString(new UserResponse.DetailDTO(author))))
            .isEqualTo(json.readTree("""
                {"id":7,"userId":"tester","nickname":"name","email":"test@example.com","profile":"bio"}
                """));
        assertThat(json.readTree(json.writeValueAsString(
            new ApiResponse<>(true, "로그인 성공", new AuthResponse.LoginDTO("token")))))
            .isEqualTo(json.readTree("""
                {"success":true,"message":"로그인 성공","data":{"accessToken":"token"}}
                """));
        assertThat(new PostRequest.CreateDTO("title", "body").toEntity(author).getUser()).isSameAs(author);
    }

    private Set<String> invalidFields(Object request) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString()).collect(Collectors.toSet());
        }
    }
}
