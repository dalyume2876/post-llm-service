package com.project.postllmservice.dto.request;

import com.project.postllmservice.entity.Post;
import com.project.postllmservice.entity.User;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor 
@AllArgsConstructor 
@Data @Builder 
public class CreatePostRequestDTO {

    @NotBlank
    @Size(max = 50) 
    private String postName;
    private String postContent;
    
    public Post toEntity(User user) {
        return Post.builder()
            .postName(postName)
            .postContent(postContent)
            .user(user)
            .build();
    }
}
