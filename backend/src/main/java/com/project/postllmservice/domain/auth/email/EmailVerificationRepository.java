package com.project.postllmservice.domain.auth.email;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

//    비관적 락
    @Lock(LockModeType.PESSIMISTIC_WRITE) // 기존 인증 기록을 조회한 뒤 lastSentAt을 확인하고 갱신하기까지 같은 행을 잠군다
    Optional<EmailVerification> findByEmail(String email);
}
