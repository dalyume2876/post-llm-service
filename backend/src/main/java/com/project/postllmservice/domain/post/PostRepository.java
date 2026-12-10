package com.project.postllmservice.domain.post;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long>{

    @Query("""
    SELECT p
    FROM Post p
    JOIN FETCH p.user
    WHERE p.postStatus = :status
    """)
    List<Post> findAllByStatusJoinUser(@Param("status") PostStatus status);

    @Query("""
    SELECT p
    FROM Post p
    JOIN FETCH p.user
    WHERE p.id = :id AND p.postStatus = :status
    """)
    Optional<Post> findByIdAndStatusJoinUser(
            @Param("id") Long id,
            @Param("status") PostStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Post> findForUpdateByIdAndPostStatus(Long id, PostStatus postStatus);
}
