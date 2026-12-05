package com.project.postllmservice.domain.post.dto;

import com.project.postllmservice.domain.post.Post;
import com.project.postllmservice.global.util.MyDateUtil;

public final class PostResponse {
    private PostResponse() {}

    public record CreateDTO(Long id, String postName) {}

    public record DetailDTO(
        String postName, String postContent, String uploadedAt, String updatedAt,
        Long userId, String nickname, String profile
    ) {
        public DetailDTO(Post post) {
            this(post.getPostName(), post.getPostContent(),
                MyDateUtil.timestampFormat(post.getUploadedAt()),
                MyDateUtil.timestampFormat(post.getUpdatedAt()),
                post.getUser().getId(), post.getUser().getNickname(), post.getUser().getProfile());
        }
    }

    public record ListDTO(
        String postName, String postContent, String uploadedAt, String updatedAt, String nickname
    ) {
        public ListDTO(Post post) {
            this(post.getPostName(), post.getPostContent(),
                MyDateUtil.timestampFormat(post.getUploadedAt()),
                MyDateUtil.timestampFormat(post.getUpdatedAt()), post.getUser().getNickname());
        }
    }
}
