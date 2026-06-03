package com.example.auth_service.service;

import com.example.auth_service.config.RabbitMqConfig;
import com.example.auth_service.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserEventProducer {
    private final RabbitTemplate rabbitTemplate;

    public void sendUserRegisteredEvent(
            String email,
            String verificationToken
    ){
        UserRegisteredEvent event = new UserRegisteredEvent(
                email,
                verificationToken
        );

        rabbitTemplate.convertAndSend(
                RabbitMqConfig.USER_EXCHANGE,
                RabbitMqConfig.USER_REGISTERED_ROUTING_KEY,
                event
        );
    }
}
