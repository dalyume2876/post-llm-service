package com.project.postllmservice.domain.auth.email;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailVerificationMailer {
    private final JavaMailSender mailSender;
    private final String from;
    private final int ttlMinutes;

    public EmailVerificationMailer(
            JavaMailSender mailSender,
            @Value("${app.email-verification.from}") String from,
            @Value("${app.email-verification.ttl-minutes}") int ttlMinutes) {
        this.mailSender = mailSender;
        this.from = from;
        this.ttlMinutes = ttlMinutes;
    }

    public void sendCode(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("회원가입 이메일 인증 코드");
        message.setText("인증 코드는 " + code + "입니다. " + ttlMinutes + "분 뒤 인증이 만료됩니다.");

        mailSender.send(message);
    }
}
