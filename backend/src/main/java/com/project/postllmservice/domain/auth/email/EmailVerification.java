package com.project.postllmservice.domain.auth.email;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@Table(name = "email_verification")
@NoArgsConstructor
@AllArgsConstructor
public class EmailVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String email;

    @Column(nullable = false, length = 64)
    private String codeDigest;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private Instant lastSentAt;

    @Column(nullable = false)
    private int failedAttempts;

    private Instant consumeAt;

    public void consume(Instant now) {
        this.consumeAt = now;
    }

    public EmailVerification(String email, String codeDigest, Instant expiresAt, Instant lastSentAt) {
        this.email = email;
        this.codeDigest = codeDigest;
        this.expiresAt = expiresAt;
        this.lastSentAt = lastSentAt;
        this.failedAttempts = 0;
    }

    public void reissue(String codeDigest, Instant expiresAt, Instant sentAt) {
        this.codeDigest = codeDigest;
        this.expiresAt = expiresAt;
        this.lastSentAt = sentAt;
        this.failedAttempts = 0;
        this.consumeAt = null;
    }

//    실패 횟수 초과확인
    public boolean hasReachedAttemptLimit(int maxAttempts) {
        return failedAttempts >= maxAttempts;
    }

//    실패 횟수 카운트
    public void recordFailedAttempt() {
        this.failedAttempts++;
    }
}
