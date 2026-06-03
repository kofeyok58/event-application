package com.example.auth_service.service;

import com.example.auth_service.dto.AuthDto;
import com.example.auth_service.entity.User;
import com.example.auth_service.entity.VerificationToken;
import com.example.auth_service.repository.RefreshTokenRepository;
import com.example.auth_service.repository.UserRepository;
import com.example.auth_service.repository.VerificationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private EmailService emailService;

    @Mock
    private TwoFactorService twoFactorService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private AuthDto.RegisterRequest registerRequest;
    private User user;
    private VerificationToken verificationToken;

    @BeforeEach
    void setUp() {
        registerRequest = new AuthDto.RegisterRequest();
        registerRequest.setEmail("test@example.com");
        registerRequest.setPassword("password123");

        user = User.builder()
                .id(1L)
                .email("test@example.com")
                .password("encodedPassword")
                .role(User.Role.USER)
                .enabled(false)
                .build();

        verificationToken = VerificationToken.builder()
                .id(1L)
                .user(user)
                .token("test-token")
                .expiresAt(LocalDateTime.now().plusHours(24))
                .used(false)
                .build();
    }

    @Test
    void register_Success() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(verificationTokenRepository.save(any(VerificationToken.class))).thenReturn(verificationToken);
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString());

        AuthDto.MessageResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals("Регистрация успешна. Проверьте email для подтверждения аккаунта", response.getMessage());
        verify(userRepository, times(1)).save(any(User.class));
        verify(verificationTokenRepository, times(1)).save(any(VerificationToken.class));
        verify(emailService, times(1)).sendVerificationEmail(anyString(), anyString());
    }

    @Test
    void register_EmailAlreadyExists_ThrowsException() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThrows(RuntimeException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void setAdminRole_Success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        AuthDto.MessageResponse response = authService.setAdminRole("test@example.com");

        assertNotNull(response);
        assertEquals("Пользователь назначен администратором", response.getMessage());
        assertEquals(User.Role.ADMIN, user.getRole());
    }

    @Test
    void setAdminRole_UserNotFound_ThrowsException() {
        when(userRepository.findByEmail("notfound@example.com")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.setAdminRole("notfound@example.com"));
    }

    @Test
    void setModeratorRole_Success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        AuthDto.MessageResponse response = authService.setModeratorRole("test@example.com");

        assertNotNull(response);
        assertEquals("Пользователь назначен модератором", response.getMessage());
        assertEquals(User.Role.MODERATOR, user.getRole());
    }
}