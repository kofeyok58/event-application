package com.example.auth_service.service;

import com.example.auth_service.dto.AuthDto;
import com.example.auth_service.entity.RefreshToken;
import com.example.auth_service.entity.User;
import com.example.auth_service.entity.VerificationToken;
import com.example.auth_service.repository.RefreshTokenRepository;
import com.example.auth_service.repository.UserRepository;
import com.example.auth_service.repository.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final TwoFactorService twoFactorService;
    private final AuthenticationManager authenticatorManager;
    private final PasswordEncoder passwordEncoder;

//    private final UserEventProducer userEventProducer;

    public AuthDto.MessageResponse register(AuthDto.RegisterRequest request){
        String email = request.getEmail().trim().toLowerCase(); // нормализация email

        if(userRepository.existsByEmail(email)){
            throw new RuntimeException("Пользователь с таким email уже существует");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword()); // шифруем пароль

        User user = User.builder()
                .email(email)
                .password(encodedPassword)
                .build();

        User savedUser = userRepository.save(user);

        VerificationToken verificationToken = VerificationToken.builder()
                .user(savedUser)
                .expiresAt(LocalDateTime.now().plusHours(24))
                .used(false)
                .build();

        VerificationToken savedToken = verificationTokenRepository.save(verificationToken);

        emailService.sendVerificationEmail(savedUser.getEmail(), savedToken.getToken());

//        userEventProducer.sendUserRegisteredEvent(
//                savedUser.getEmail(),
//                savedToken.getToken());

        return new AuthDto.MessageResponse("Регистрация успешна. Проверьте email для подтверждения аккаунта");
    }

    public AuthDto.MessageResponse setAdminRole(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.setRole(User.Role.ADMIN);
        userRepository.save(user);

        return new AuthDto.MessageResponse("Пользователь назначен администратором");
    }


    public AuthDto.MessageResponse verifyEmail(String token){
        VerificationToken verificationToken = verificationTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Неверный токен"));

        if (verificationToken.isUsed()){
            throw new RuntimeException("Токен уже был использован");
        }

        if (verificationToken.isExpired()){
            throw new RuntimeException("Срок действия токена истёк");
        }

        User user = verificationToken.getUser();
        user.setEnabled(true);

        verificationToken.setUsed(true);

        userRepository.save(user);
        verificationTokenRepository.save(verificationToken);
        return new AuthDto.MessageResponse("Email успешно подтверждён");
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request){
        String email = request.getEmail().trim().toLowerCase();

        authenticatorManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(()-> new RuntimeException("Пользователь не найден"));

        if (!user.isEnabled()){
            throw new RuntimeException("Email не подтверждён");
        }

        if(user.isTwoFactorEnabled()){

            if (request.getTotpCode() == null || request.getTotpCode().isBlank()) {
                return AuthDto.AuthResponse.twoFactorRequired();
            }
            boolean isCodeValid = twoFactorService.validateCode(user.getTwoFactorSecret(),
                    request.getTotpCode());
            if(!isCodeValid){
                throw new RuntimeException("Неверный код двухфакторной аутентификации");
            }
        }

        String accessToken = jwtService.generateToken(user);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .revoked(false)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();

        RefreshToken savedRefreshToken = refreshTokenRepository.save(refreshToken);

        AuthDto.AuthResponse response = new AuthDto.AuthResponse(accessToken, savedRefreshToken.getToken());
        response.setUserId(user.getId());  // Добавить эту строку
        response.setRole(user.getRole().name());  // Добавить роль
        return response;
    }

    public AuthDto.AuthResponse refreshToken(AuthDto.RefreshTokenRequest request){
        String token = request.getRefreshToken();
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Неверный refresh token"));

        if(refreshToken.isRevoked()){
            throw new RuntimeException("Refresh token отозван");
        }

        if(refreshToken.isExpired()){
            throw new RuntimeException("Срок действия refresh token истёк");
        }

        User user = refreshToken.getUser();
        String accessToken = jwtService.generateToken(user);

        return new AuthDto.AuthResponse(accessToken, refreshToken.getToken());
    }

    public AuthDto.MessageResponse logout(AuthDto.RefreshTokenRequest request){
        String token = request.getRefreshToken();

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(()-> new RuntimeException("Неверный refresh token"));

        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
        return new AuthDto.MessageResponse("Вы успешно вышли из системы");
    }

    public AuthDto.TwoFactorSetupResponse setupTwoFactor(String email){
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(()-> new RuntimeException("Пользователь не найден"));

        String secret = twoFactorService.generateSecret();
        String qrCodeUrl = twoFactorService.generateQrCodeUrl(user.getEmail(), secret);
        user.setTwoFactorSecret(secret);
        userRepository.save(user);

        return new AuthDto.TwoFactorSetupResponse(secret, qrCodeUrl);
    }

    public AuthDto.MessageResponse confirmTwoFactor (String email, AuthDto.TwoFactorVerifyRequest request){
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(()-> new RuntimeException("Пользователь не найден"));

        if(user.getTwoFactorSecret() == null || user.getTwoFactorSecret().isBlank()){
            throw new RuntimeException("Двухфакторная аутентификация не настроена");
        }

        boolean isCodeValid = twoFactorService.validateCode(user.getTwoFactorSecret(), request.getCode());

        if (!isCodeValid){
            throw new RuntimeException("Неверный код подтверждения");
        }
        user.setTwoFactorEnabled(true);
        userRepository.save(user);
        return new AuthDto.MessageResponse("Двухфакторная аутентификация успешно включена");
    }

    public AuthDto.MessageResponse disableTwoFactor (String email){
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(()-> new RuntimeException("Пользователь не найден"));

        user.setTwoFactorEnabled(false);
        user.setTwoFactorSecret(null);
        userRepository.save(user);
        return new AuthDto.MessageResponse("Двухфакторная аутентификация отключена");
    }


    public AuthDto.MessageResponse setModeratorRole(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.setRole(User.Role.MODERATOR);
        userRepository.save(user);

        return new AuthDto.MessageResponse("Пользователь назначен модератором");
    }

}
