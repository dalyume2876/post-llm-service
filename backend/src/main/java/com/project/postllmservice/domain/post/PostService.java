package com.project.postllmservice.domain.post;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.dto.PostResponse;
import com.project.postllmservice.domain.post.Post;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.post.PostJpaRepository;
import com.project.postllmservice.domain.user.UserJpaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostJpaRepository postJpaRepository;
    private final UserJpaRepository userJpaRepository;
    private Long tempUserId = 1L; // TODO 회원가입 구현이 안되었기에, 임시로 사용

    public PostResponse.DetailDTO detailPost(Long id) {
        Post post = postJpaRepository.findByIdJoinUser(id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        return new PostResponse.DetailDTO(post);
    }

    public List<PostResponse.ListDTO> findAllPosts() {

        List<Post> postList = postJpaRepository.findAllPostsJoinUser();

        return postList.stream().map(PostResponse.ListDTO::new).toList();
    }

    // TODO 시큐리티 제작 후 id받기
    @Transactional(rollbackFor = Exception.class)
    public void addPost(PostRequest.CreateDTO requestDto) {
        User user = userJpaRepository.getReferenceById(tempUserId);
        Post post = requestDto.toEntity(user);

        postJpaRepository.save(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostResponse.DetailDTO updatePost(Long id, PostRequest.UpdateDTO requestDTO) {
        Post post = postJpaRepository.findByIdJoinUser(id).orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        post.update(requestDTO.postName(), requestDTO.postContent());

        return new PostResponse.DetailDTO(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long id) {
        Post post = postJpaRepository.findByIdJoinUser(id).orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        postJpaRepository.delete(post);

    }

}
