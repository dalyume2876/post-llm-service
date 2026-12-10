package com.project.postllmservice.domain.post;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.dto.PostResponse;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public PostResponse.DetailDTO detailPost(Long id) {
        Post post = postRepository.findByIdAndStatusJoinUser(id,PostStatus.PUBLISHED)
                    .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        return new PostResponse.DetailDTO(post);
    }

    public List<PostResponse.ListDTO> findAllPosts() {

        List<Post> postList = postRepository.findAllByStatusJoinUser(PostStatus.PUBLISHED);

        return postList.stream().map(PostResponse.ListDTO::new).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public PostResponse.CreateDTO addPost(Long userId, PostRequest.CreateDTO requestDto) {
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        Post post = requestDto.toEntity(user);
        Post savedPost = postRepository.save(post);

        return new PostResponse.CreateDTO(
                savedPost.getId(),
                savedPost.getPostName()
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public PostResponse.DetailDTO updatePost(Long id, Long requesterId, PostRequest.UpdateDTO requestDTO) {
        Post post = findPublishedPostForChange(id, requesterId);

        post.update(requestDTO.postName(), requestDTO.postContent());

        return new PostResponse.DetailDTO(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long id, Long requesterId) {
        Post post = findPublishedPostForChange(id, requesterId);
        post.markDeleted();
    }

    private Post findPublishedPostForChange(Long id, Long requesterId) {
        Post post = postRepository.findForUpdateByIdAndPostStatus(id, PostStatus.PUBLISHED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (!post.getUser().getId().equals(requesterId)) {
            throw new BusinessException(ErrorCode.POST_ACCESS_DENIED);
        }

        return post;
    }

}
