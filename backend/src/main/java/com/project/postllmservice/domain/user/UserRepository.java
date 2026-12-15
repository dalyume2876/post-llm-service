package com.project.postllmservice.domain.user;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long>{
    
    @Query("""
        SELECT u
        FROM User u
        WHERE u.email = :email
    """)
    Optional<User> findByEmail(@Param("email") String email);

    @Query("""
        SELECT u
        FROM User u
        WHERE u.userId = :userId
    """)
    Optional<User> findByUserId(@Param("userId") String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}
