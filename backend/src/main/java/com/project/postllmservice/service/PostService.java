package com.project.postllmservice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.common.exception.BusinessException;
import com.project.postllmservice.common.exception.ErrorCode;
import com.project.postllmservice.dto.request.CreatePostRequestDTO;
import com.project.postllmservice.dto.request.UpdatePostRequestDTO;
import com.project.postllmservice.dto.response.PostDetailResponseDTO;
import com.project.postllmservice.dto.response.PostListResponseDTO;
import com.project.postllmservice.entity.Post;
import com.project.postllmservice.entity.User;
import com.project.postllmservice.repository.PostJpaRepository;
import com.project.postllmservice.repository.UserJpaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostJpaRepository postJpaRepository;
    private final UserJpaRepository userJpaRepository;
    private Long tempUserId = 1L; // TODO 회원가입 구현이 안되었기에, 임시로 사용

    public PostDetailResponseDTO detailPost(Long id) {
        Post post = postJpaRepository.findByIdJoinUser(id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        return PostDetailResponseDTO.from(post);
    }

    public List<PostListResponseDTO> findAllPosts() {

        List<Post> postList = postJpaRepository.findAllPostsJoinUser();

        return postList.stream().map(PostListResponseDTO::from).toList();
    }

    // todo 시큐리티 제작 후 id받기
    @Transactional(rollbackFor = Exception.class)
    public void addPost(CreatePostRequestDTO requestDto) {
        User user = userJpaRepository.getReferenceById(tempUserId);
        Post post = requestDto.toEntity(user);

        postJpaRepository.save(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostDetailResponseDTO updatePost(Long id, UpdatePostRequestDTO requestDTO) {
        Post post = postJpaRepository.findByIdJoinUser(id).orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        post.update(requestDTO.getPostName(), requestDTO.getPostContent());

        return PostDetailResponseDTO.from(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long id) {
        Post post = postJpaRepository.findByIdJoinUser(id).orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        postJpaRepository.delete(post);

    }

}
