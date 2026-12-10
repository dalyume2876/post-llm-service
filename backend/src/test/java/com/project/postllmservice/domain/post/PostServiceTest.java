package com.project.postllmservice.domain.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserRepository;
import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.global.util.MyDateUtil;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {
    @Mock
    PostRepository posts;
    @Mock
    UserRepository users;
    PostService service;
    User author;
    Post post;

    @BeforeEach
    void setUp() {
        service = new PostService(posts, users);
        author = User.builder().id(7L).nickname("author").profile("profile").build();
        post = Post.builder().id(42L).postName("title").postContent("content").user(author)
            .uploadedAt(Timestamp.valueOf("2026-01-01 10:00:00"))
            .updatedAt(Timestamp.valueOf("2026-01-02 11:00:00")).build();
    }

    @Test
    void detailMapsAuthorIdAndDistinctCreationTime() {
        when(posts.findByIdAndStatusJoinUser(42L, PostStatus.PUBLISHED)).thenReturn(Optional.of(post));
        var response = service.detailPost(42L);
        assertThat(response.userId()).isEqualTo(7L);
        assertThat(response.uploadedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUploadedAt()));
        assertThat(response.updatedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUpdatedAt()));
    }

    @Test
    void listMapsAuthorAndReturnsEmptyListWhenNoPosts() {
        when(posts.findAllByStatusJoinUser(PostStatus.PUBLISHED)).thenReturn(List.of(post)).thenReturn(List.of());
        assertThat(service.findAllPosts()).singleElement().satisfies(response -> {
            assertThat(response.nickname()).isEqualTo("author");
            assertThat(response.postName()).isEqualTo("title");
        });
        assertThat(service.findAllPosts()).isEmpty();
    }

    @Test
    void createAssociatesRequestedAuthorAndReturnsSavedPost() {
        when(users.findById(7L)).thenReturn(Optional.of(author));
        when(posts.save(any(Post.class))).thenAnswer(invocation -> {
            Post savedPost = invocation.getArgument(0);
            savedPost.setId(43L);
            return savedPost;
        });

        var response = service.addPost(7L, new PostRequest.CreateDTO("new", "body"));

        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(posts).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(author);
        assertThat(saved.getValue().getPostName()).isEqualTo("new");
        assertThat(response.id()).isEqualTo(43L);
        assertThat(response.postName()).isEqualTo("new");
    }

    @Test
    void createRejectsMissingAuthorWithoutSaving() {
        assertThatThrownBy(() -> service.addPost(99L, new PostRequest.CreateDTO("new", "body")))
            .isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
        verify(posts, never()).save(any());
    }

    @Test
    void updateChangesContentAndPreservesAuthorAndCreationTime() {
        when(posts.findForUpdateByIdAndPostStatus(42L, PostStatus.PUBLISHED)).thenReturn(Optional.of(post));
        service.updatePost(42L, 7L, new PostRequest.UpdateDTO("changed", "edited"));
        assertThat(post.getPostName()).isEqualTo("changed");
        assertThat(post.getPostContent()).isEqualTo("edited");
        assertThat(post.getUser()).isSameAs(author);
        assertThat(post.getUploadedAt()).isEqualTo(Timestamp.valueOf("2026-01-01 10:00:00"));
    }

    @Test
    void deleteMarksPostAsDeleted() {
        when(posts.findForUpdateByIdAndPostStatus(42L, PostStatus.PUBLISHED)).thenReturn(Optional.of(post));
        service.deletePost(42L, 7L);
        assertThat(post.getPostStatus()).isEqualTo(PostStatus.DELETED);
        verify(posts, never()).delete(any());
    }

    @Test
    void anotherMemberCannotUpdateOrDeleteThePost() {
        when(posts.findForUpdateByIdAndPostStatus(42L, PostStatus.PUBLISHED)).thenReturn(Optional.of(post));
        assertDenied(() -> service.updatePost(42L, 8L, new PostRequest.UpdateDTO("changed", "edited")));
        assertDenied(() -> service.deletePost(42L, 8L));
        assertThat(post.getPostName()).isEqualTo("title");
        assertThat(post.getPostStatus()).isEqualTo(PostStatus.PUBLISHED);
    }

    @Test
    void missingPostReturnsBusinessErrorForReadUpdateAndDelete() {
        assertMissing(() -> service.detailPost(99L));
        assertMissing(() -> service.updatePost(99L, 7L, new PostRequest.UpdateDTO(null, null)));
        assertMissing(() -> service.deletePost(99L, 7L));
        verify(posts, never()).delete(any());
    }

    private void assertMissing(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.POST_NOT_FOUND));
    }

    private void assertDenied(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.POST_ACCESS_DENIED));
    }
}
