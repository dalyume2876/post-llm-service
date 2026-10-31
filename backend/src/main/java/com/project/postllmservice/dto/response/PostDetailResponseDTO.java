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
public class PostDetailResponseDTO {
    private String postName;
    private String postContent;
    private String uploadedAt;
    private String updatedAt;

    private Long userId;
    private String nickname;
    private String profile;
    
    public static PostDetailResponseDTO from(Post post) {
        return PostDetailResponseDTO.builder()
            .postName(post.getPostName())
            .postContent(post.getPostContent())
            .uploadedAt(MyDateUtil.timestampFormat(post.getUploadedAt()))
            .updatedAt(MyDateUtil.timestampFormat(post.getUpdatedAt()))
            .userId(post.getUser().getId())
            .nickname(post.getUser().getNickname())
            .profile(post.getUser().getProfile())
            .build();
    }
    
}
