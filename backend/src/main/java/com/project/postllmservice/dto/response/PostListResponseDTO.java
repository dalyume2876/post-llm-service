package com.project.postllmservice.dto.response;

import com.project.postllmservice.common.util.MyDateUtil;
import com.project.postllmservice.entity.Post;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor 
@AllArgsConstructor 
@Data @Builder 
public class PostListResponseDTO {
    private String postName;
    private String postContent;
    private String uploadedAt;
    private String updatedAt;

    private String nickname;

    public static PostListResponseDTO from(Post post) {
        return PostListResponseDTO.builder()
            .postName(post.getPostName())
            .postContent(post.getPostContent())
            .uploadedAt(MyDateUtil.timestampFormat(post.getUploadedAt()))
            .updatedAt(MyDateUtil.timestampFormat(post.getUpdatedAt()))
            .nickname(post.getUser().getNickname())
            .build();
    }
}
