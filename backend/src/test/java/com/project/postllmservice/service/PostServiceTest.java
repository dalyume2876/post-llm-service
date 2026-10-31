package com.project.postllmservice.service;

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

import com.project.postllmservice.common.exception.BusinessException;
import com.project.postllmservice.common.exception.ErrorCode;
import com.project.postllmservice.common.util.MyDateUtil;
import com.project.postllmservice.dto.request.CreatePostRequestDTO;
import com.project.postllmservice.dto.request.UpdatePostRequestDTO;
import com.project.postllmservice.entity.Post;
import com.project.postllmservice.entity.User;
import com.project.postllmservice.repository.PostJpaRepository;
import com.project.postllmservice.repository.UserJpaRepository;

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
        assertThat(response.getUserId()).isEqualTo(7L);
        assertThat(response.getUploadedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUploadedAt()));
        assertThat(response.getUpdatedAt()).isEqualTo(MyDateUtil.timestampFormat(post.getUpdatedAt()));
    }

    @Test
    void listMapsAuthorAndReturnsEmptyListWhenNoPosts() {
        when(posts.findAllPostsJoinUser()).thenReturn(List.of(post), List.of());
        assertThat(service.findAllPosts()).singleElement().satisfies(response -> {
            assertThat(response.getNickname()).isEqualTo("author");
            assertThat(response.getPostName()).isEqualTo("title");
        });
        assertThat(service.findAllPosts()).isEmpty();
    }

    @Test
    void createAssociatesAuthorReference() {
        when(users.getReferenceById(1L)).thenReturn(author);
        service.addPost(CreatePostRequestDTO.builder().postName("new").postContent("body").build());
        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(posts).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(author);
        assertThat(saved.getValue().getPostName()).isEqualTo("new");
    }

    @Test
    void updateChangesContentAndPreservesAuthorAndCreationTime() {
        when(posts.findByIdJoinUser(42L)).thenReturn(Optional.of(post));
        service.updatePost(42L, UpdatePostRequestDTO.builder().postName("changed").postContent("edited").build());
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
        assertMissing(() -> service.updatePost(99L, new UpdatePostRequestDTO()));
        assertMissing(() -> service.deletePost(99L));
        verify(posts, never()).delete(any());
    }

    private void assertMissing(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BusinessException.class,
            exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.POST_NOT_FOUND));
    }
}
