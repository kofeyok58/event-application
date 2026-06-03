package com.example.auth_service.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void sendVerificationEmail(String toEmail, String token){
        String verificationLink = frontendUrl + "/api/auth/verify-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Подтвердите ваш email");
        message.setText("""
                Добро пожаловать! Подтвердите ваш email перейдя по ссылке:
                
                %s
                
                Ссылка действует 24 часа.
                
                Если вы не регистрировались - просто проигнорируйте это письмо.
                
                """.formatted(verificationLink));
//        mailSender.send(message);

        System.out.println("\n =================================================");
        System.out.println("=== СИМУЛЯЦИЯ ОТПРАВКИ ПИСЬМА (ДЛЯ ТЕСТИРОВАНИЯ) ===");
        System.out.println("Кому: " + toEmail);
        System.out.println("Тема: " + message.getSubject());
        System.out.println("Текст письма: \n " + message.getText());
        System.out.println("\n =================================================");
    }
}
