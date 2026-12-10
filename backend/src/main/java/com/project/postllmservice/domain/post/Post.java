package com.project.postllmservice.domain.post;

import com.project.postllmservice.domain.user.User;


import java.sql.Timestamp;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor 
@AllArgsConstructor 
@Data @Builder 
@Entity 
@Table(name = "post")
public class Post {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String postName;

    private String postContent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @CreationTimestamp 
    private Timestamp uploadedAt;

    @UpdateTimestamp 
    private Timestamp updatedAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PostStatus postStatus = PostStatus.PUBLISHED;

    public void markDeleted() {
        this.postStatus = PostStatus.DELETED;
    }

    public void update(String postName, String postContent) {
        this.postName = postName;
        this.postContent = postContent;
    }
}
