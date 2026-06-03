package com.example.auth_service.controller;

import com.example.auth_service.dto.AuthDto;
import com.example.auth_service.entity.User;
import com.example.auth_service.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public AuthDto.MessageResponse register(@Valid @RequestBody AuthDto.RegisterRequest request){
        return authService.register(request);
    }

    @PostMapping("/set-admin")
    public AuthDto.MessageResponse setAdmin(@RequestParam String email) {
        return authService.setAdminRole(email);
    }

    @PostMapping("/set-moderator")
    public AuthDto.MessageResponse setModerator(@RequestParam String email) {
        return authService.setModeratorRole(email);
    }

    @GetMapping("/verify-email")
    public AuthDto.MessageResponse verify(@RequestParam String token){
        return authService.verifyEmail(token);
    }

    @PostMapping("/login")
    public AuthDto.AuthResponse login(@Valid @RequestBody AuthDto.LoginRequest request){
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthDto.AuthResponse refreshToken(@Valid @RequestBody AuthDto.RefreshTokenRequest request){
        return authService.refreshToken(request);
    }

    @GetMapping("/me")
    public User getCurrentUser(@AuthenticationPrincipal User user) {
        return user;
    }

    @PostMapping("/logout")
    public AuthDto.MessageResponse logout(@Valid @RequestBody AuthDto.RefreshTokenRequest request){
        return authService.logout(request);
    }

    @PostMapping("/2fa/setup")
    public AuthDto.TwoFactorSetupResponse setupTwoFactor(@RequestParam String email){
        return authService.setupTwoFactor(email);
    }

    @PostMapping("/2fa/confirm")
    public AuthDto.MessageResponse confirm(
            @RequestParam String email,
            @Valid @RequestBody AuthDto.TwoFactorVerifyRequest request){
        return authService.confirmTwoFactor(email, request);
    }

    @PostMapping("/2fa/disable")
    public AuthDto.MessageResponse disableTwoFactor(@RequestParam String email){
        return authService.disableTwoFactor(email);
    }
}