package com.project.postllmservice.domain.post;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.global.util.MyDateUtil;
import com.project.postllmservice.domain.post.dto.PostRequest;
import com.project.postllmservice.domain.post.Post;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.post.PostJpaRepository;
import com.project.postllmservice.domain.user.UserJpaRepository;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {
    @Mock PostJpaRepository posts;
    @Mock UserJpaRepository users;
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
        when(posts.findByIdJoinUser(42L)).thenReturn(Optional.of(post));
        var response = service.detailPost(42L);
        assertThat(response.userId()).isEqualTo(7L);
        assertThat(response.uploadedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUploadedAt()));
        assertThat(response.updatedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUpdatedAt()));
    }

    @Test
    void listMapsAuthorAndReturnsEmptyListWhenNoPosts() {
        when(posts.findAllPostsJoinUser()).thenReturn(List.of(post)).thenReturn(List.of());
        assertThat(service.findAllPosts()).singleElement().satisfies(response -> {
            assertThat(response.nickname()).isEqualTo("author");
            assertThat(response.postName()).isEqualTo("title");
        });
        assertThat(service.findAllPosts()).isEmpty();
    }

    @Test
    void createAssociatesAuthorReference() {
        when(users.getReferenceById(1L)).thenReturn(author);
        service.addPost(new PostRequest.CreateDTO("new", "body"));
        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(posts).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(author);
        assertThat(saved.getValue().getPostName()).isEqualTo("new");
    }

    @Test
    void updateChangesContentAndPreservesAuthorAndCreationTime() {
        when(posts.findByIdJoinUser(42L)).thenReturn(Optional.of(post));
        service.updatePost(42L, new PostRequest.UpdateDTO("changed", "edited"));
        assertThat(post.getPostName()).isEqualTo("changed");
        assertThat(post.getPostContent()).isEqualTo("edited");
        assertThat(post.getUser()).isSameAs(author);
        assertThat(post.getUploadedAt()).isEqualTo(Timestamp.valueOf("2026-01-01 10:00:00"));
    }

    @Test
    void deleteRemovesLoadedPost() {
        when(posts.findByIdJoinUser(42L)).thenReturn(Optional.of(post));
        service.deletePost(42L);
        verify(posts).delete(post);
    }

    @Test
    void missingPostReturnsBusinessErrorForReadUpdateAndDelete() {
        assertMissing(() -> service.detailPost(99L));
        assertMissing(() -> service.updatePost(99L, new PostRequest.UpdateDTO(null, null)));
        assertMissing(() -> service.deletePost(99L));
        verify(posts, never()).delete(any());
    }

    private void assertMissing(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.POST_NOT_FOUND));
    }
}
