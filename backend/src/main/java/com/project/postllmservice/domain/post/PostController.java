package com.project.postllmservice.domain.post;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.dto.PostResponse;
import com.project.postllmservice.global.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;

    // @GetMapping("/test-error")
    // public void testError() {
    //     throw new RuntimeException("테스트용 서버 오류");
    // }

    @GetMapping("post/{id}")
    public ResponseEntity<ApiResponse<PostResponse.DetailDTO>> detailPost(@PathVariable("id") Long id) {

        PostResponse.DetailDTO post = postService.detailPost(id);

        ApiResponse<PostResponse.DetailDTO> response = new ApiResponse<PostResponse.DetailDTO>(true, "게시글 조회 성공", post);

        return ResponseEntity.ok(response);
    }

    @GetMapping({ "/", "post/list" })
    public ResponseEntity<ApiResponse<List<PostResponse.ListDTO>>> findAllPosts() {

        List<PostResponse.ListDTO> post = postService.findAllPosts();
        ApiResponse<List<PostResponse.ListDTO>> response = new ApiResponse<List<PostResponse.ListDTO>>(true, "게시글 조회 성공",
                post);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<PostResponse.CreateDTO>> addPost(
            @Valid @RequestBody PostRequest.CreateDTO reqDTO,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long authorId = Long.valueOf(jwt.getSubject());
        PostResponse.CreateDTO createDTO = postService.addPost(authorId ,reqDTO);

        ApiResponse<PostResponse.CreateDTO> response = new ApiResponse<>(true, "생성 완료", createDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("post/{id}")
    public ResponseEntity<ApiResponse<PostResponse.DetailDTO>> updatePost(
            @PathVariable("id") Long id,
            @RequestBody @Valid PostRequest.UpdateDTO reqDTO,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long requesterId = Long.valueOf(jwt.getSubject());
        PostResponse.DetailDTO post = postService.updatePost(id, requesterId, reqDTO);

        ApiResponse<PostResponse.DetailDTO> response = new ApiResponse<PostResponse.DetailDTO>(true, "게시글 수정 완료", post);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("post/{id}")
    public ResponseEntity<Void> deletePost(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long requesterId = Long.valueOf(jwt.getSubject());
        postService.deletePost(id, requesterId);

        return ResponseEntity.noContent().build();
    }
}
