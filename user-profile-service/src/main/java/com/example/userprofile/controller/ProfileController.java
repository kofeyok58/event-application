package com.example.userprofile.controller;

import com.example.userprofile.dto.ProfileDto;
import com.example.userprofile.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    public ResponseEntity<ProfileDto.ProfileResponse> createProfile(
            @RequestBody ProfileDto.CreateProfileRequest request,
            HttpServletRequest httpRequest) {

        System.out.println("=== POST /api/profile ===");

        // Получаем данные из заголовков (устанавливаются в API Gateway)
        String userIdHeader = httpRequest.getHeader("X-User-Id");
        String email = httpRequest.getHeader("X-User-Email");
        String role = httpRequest.getHeader("X-User-Role");

        System.out.println("Headers - userId: " + userIdHeader + ", email: " + email + ", role: " + role);

        // Используем данные из заголовков, если они есть
        if (userIdHeader != null && request.getUserId() == null) {
            request.setUserId(Long.parseLong(userIdHeader));
        }
        if (email != null && request.getEmail() == null) {
            request.setEmail(email);
        }
        if (role != null && request.getRole() == null) {
            request.setRole(role);
        }

        // Если всё ещё нет userId - ошибка
        if (request.getUserId() == null) {
            return ResponseEntity.badRequest().build();
        }

        ProfileDto.ProfileResponse response = profileService.createProfile(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ProfileDto.ProfileResponse> getProfile(@PathVariable Long userId) {
        System.out.println("=== GET /api/profile/" + userId);

        ProfileDto.ProfileResponse response = profileService.getProfileByUserId(userId);
        if (response == null) {
            // Создаём профиль по умолчанию, если не найден
            ProfileDto.CreateProfileRequest createRequest = new ProfileDto.CreateProfileRequest();
            createRequest.setUserId(userId);
            createRequest.setFirstName("User_" + userId);
            createRequest.setEmail("user" + userId + "@example.com");
            createRequest.setRole("USER");
            response = profileService.createProfile(createRequest);
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<ProfileDto.ProfileResponse> getMyProfile(HttpServletRequest request) {
        System.out.println("=== GET /api/profile/me ===");

        // Получаем userId из заголовка (устанавливается в API Gateway)
        String userIdHeader = request.getHeader("X-User-Id");
        String email = request.getHeader("X-User-Email");
        String role = request.getHeader("X-User-Role");

        System.out.println("Headers - userId: " + userIdHeader + ", email: " + email + ", role: " + role);

        Long userId = null;
        if (userIdHeader != null) {
            try {
                userId = Long.parseLong(userIdHeader);
            } catch (NumberFormatException e) {
                System.err.println("Invalid userId header: " + userIdHeader);
            }
        }

        // Если нет в заголовке, пробуем из параметра
        if (userId == null) {
            String userIdParam = request.getParameter("userId");
            if (userIdParam != null) {
                try {
                    userId = Long.parseLong(userIdParam);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid userId param: " + userIdParam);
                }
            }
        }

        if (userId == null) {
            return ResponseEntity.badRequest().build();
        }

        ProfileDto.ProfileResponse response = profileService.getOrCreateProfile(userId);

        // Обновляем email и роль из токена, если они изменились
        if (email != null && !email.equals(response.getEmail())) {
            profileService.updateProfileEmail(userId, email);
            response.setEmail(email);
        }
        if (role != null && !role.equals(response.getRole())) {
            profileService.updateProfileRole(userId, role);
            response.setRole(role);
        }

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<ProfileDto.ProfileResponse> updateProfile(
            @PathVariable Long userId,
            @RequestBody ProfileDto.UpdateProfileRequest request) {
        System.out.println("=== PUT /api/profile/" + userId);
        System.out.println("Request data: " + request);

        ProfileDto.ProfileResponse response = profileService.updateProfile(userId, request);
        return ResponseEntity.ok(response);
    }
}