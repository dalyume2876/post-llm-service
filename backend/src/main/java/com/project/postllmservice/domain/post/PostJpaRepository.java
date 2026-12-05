package com.project.postllmservice.domain.post;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostJpaRepository extends JpaRepository<Post, Long>{
    
    @Query("""
        SELECT p
        FROM Post p
        JOIN FETCH p.user u
    """)
    List<Post> findAllPostsJoinUser();

    @Query("""
        SELECT p
        FROM Post p
        JOIN FETCH p.user u
        WHERE p.id = :id
        """)
    Optional<Post> findByIdJoinUser(@Param("id") Long id);
}
