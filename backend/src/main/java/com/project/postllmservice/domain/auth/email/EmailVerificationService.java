package com.project.postllmservice.domain.auth.email;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class EmailVerificationService {

    @Value("${app.email-verification.ttl-minutes}")
    private int ttlMinutes;
    private static final String HMAC_ALGORITHM = "HmacSHA256";


    private final EmailVerificationRepository emailVerificationRepository;
    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec digestKey;

//    생성자.
    public EmailVerificationService(
            EmailVerificationRepository emailVerificationRepository,
            @Value("${app.email-verification.secret}") String encodedSecret
    ) {
        this.emailVerificationRepository = emailVerificationRepository;

        byte[] keyBytes = Base64.getDecoder().decode(encodedSecret);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("이메일 인증키는 최소 32바이트여야 합니다.");
        }

        this.digestKey = new SecretKeySpec(keyBytes, HMAC_ALGORITHM);

    }

//    인증할 이메일을 받아서 코드 발급
    @Transactional
    public String issueCode(String email) {

//        Java 컴파일러에게 변수타입을 정하게 함. 선언문이 길어지지않게 하기위해 설정.
        var existing = emailVerificationRepository.findByEmail(email);
        Instant now = Instant.now();

        if (existing.isPresent() && now.isBefore(existing.get().getLastSentAt().plusSeconds(60))) {
            throw new BusinessException(ErrorCode.EMAIL_VERIFICATION_RESEND_TOO_SOON);
        }

        Instant expiresAt = now.plus(Duration.ofMinutes(ttlMinutes));
        String code = generateCode();
        String codeDigest = digest(email, code);

        EmailVerification verification = existing
                .map(record -> {
                    record.reissue(codeDigest, expiresAt, now);
                    return record;
                }).orElseGet(() -> new EmailVerification(email, codeDigest, expiresAt, now));

        emailVerificationRepository.save(verification);
        return code;
    }

//    인증코드 검증
    @Transactional(propagation = Propagation.MANDATORY) // 이 메서드를 이미 시작된 가입 트랜잭션 안에서 실행
    public boolean verifyAndConsume(String email, String code) {
        EmailVerification verification = emailVerificationRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_EMAIL_VERIFICATION));

        Instant now = Instant.now();
        if(verification.getConsumeAt() != null
                || !Instant.now().isBefore(verification.getExpiresAt())
                || verification.hasReachedAttemptLimit(5)) {
            throw new BusinessException(ErrorCode.INVALID_EMAIL_VERIFICATION);
        }

        byte[] excepted = verification.getCodeDigest().getBytes(StandardCharsets.UTF_8); // 인증코드 기대값
        byte[] submitted = digest(email, code).getBytes(StandardCharsets.UTF_8); // 사용자가 입력한 인증코드

        if (!MessageDigest.isEqual(excepted, submitted)) {
            verification.recordFailedAttempt();
            return false;
        }

        verification.consume(now);
        return true;
    }

//    실제 인증코드를 생성함
    private String generateCode() {
        return String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
    }

//    이메일과 코드를 묶고 HMAC을 계산함
    private String digest(String email, String code) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(digestKey);

            byte[] input = (email + "\n" + code).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(mac.doFinal(input));
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("이메일 인증 코드 검증값 생성에 실패했습니다.", e);
        }
    }
}
