package com.project.postllmservice.domain.post.dto;

import com.project.postllmservice.domain.post.Post;
import com.project.postllmservice.domain.user.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PostRequest {
    private PostRequest() {}

    public record CreateDTO(
        @NotBlank @Size(max = 50) String postName,
        String postContent
    ) {
        public Post toEntity(User user) {
            return Post.builder().postName(postName).postContent(postContent).user(user).build();
        }
    }

    public record UpdateDTO(
        @NotBlank(message = "게시글 제목을 입력해주세요.") String postName,
        String postContent
    ) {}
}
