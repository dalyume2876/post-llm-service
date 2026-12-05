package com.project.postllmservice.domain.post;

import java.util.List;

import com.project.postllmservice.domain.auth.dto.AuthRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.dto.PostResponse;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserJpaRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostJpaRepository postJpaRepository;
    private final UserJpaRepository userJpaRepository;

    public PostResponse.DetailDTO detailPost(Long id) {
        Post post = postJpaRepository.findByIdJoinUser(id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        return new PostResponse.DetailDTO(post);
    }

    public List<PostResponse.ListDTO> findAllPosts() {

        List<Post> postList = postJpaRepository.findAllPostsJoinUser();

        return postList.stream().map(PostResponse.ListDTO::new).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public PostResponse.CreateDTO addPost(Long userId, PostRequest.CreateDTO requestDto) {
        User user = userJpaRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        Post post = requestDto.toEntity(user);
        Post savedPost = postJpaRepository.save(post);

        return new PostResponse.CreateDTO(
                savedPost.getId(),
                savedPost.getPostName()
        );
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
