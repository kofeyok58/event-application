package com.example.userprofile.service;

import com.example.userprofile.dto.ProfileDto;
import com.example.userprofile.entity.Profile;
import com.example.userprofile.entity.ProfileImage;
import com.example.userprofile.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final ProfileRepository profileRepository;

    @Transactional
    public ProfileDto.ProfileResponse createProfile(ProfileDto.CreateProfileRequest request) {
        System.out.println("=== createProfile START ===");
        System.out.println("Request userId: " + request.getUserId());
        System.out.println("Request email: " + request.getEmail());

        if (profileRepository.findByUserId(request.getUserId()).isPresent()) {
            System.out.println("Profile already exists, returning existing");
            Profile existingProfile = profileRepository.findByUserId(request.getUserId()).get();
            return mapToResponse(existingProfile);
        }

        Profile profile = new Profile();
        profile.setUserId(request.getUserId());
        profile.setEmail(request.getEmail() != null ? request.getEmail() : "user" + request.getUserId() + "@example.com");
        profile.setFirstName(request.getFirstName() != null ? request.getFirstName() : "User");
        profile.setLastName(request.getLastName() != null ? request.getLastName() : "");
        profile.setBio(request.getBio() != null ? request.getBio() : "");
        profile.setPhone(request.getPhone() != null ? request.getPhone() : "");
        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setRole(request.getRole() != null ? request.getRole() : "USER");
        profile.setCreatedAt(LocalDateTime.now());
        profile.setUpdatedAt(LocalDateTime.now());

        System.out.println("Saving profile...");
        Profile savedProfile = profileRepository.save(profile);
        System.out.println("Saved profile with id: " + savedProfile.getId());

        return mapToResponse(savedProfile);
    }

    @Transactional(readOnly = true)
    public ProfileDto.ProfileResponse getProfileByUserId(Long userId) {
        System.out.println("=== getProfileByUserId for userId: " + userId);

        Profile profile = profileRepository.findByUserId(userId).orElse(null);

        if (profile == null) {
            System.out.println("Profile not found for userId: " + userId);
            return null;
        }

        return mapToResponse(profile);
    }

    @Transactional
    public ProfileDto.ProfileResponse getOrCreateProfile(Long userId) {
        System.out.println("=== getOrCreateProfile for userId: " + userId);

        Profile profile = profileRepository.findByUserId(userId).orElse(null);

        if (profile == null) {
            System.out.println("Profile not found, creating new...");
            ProfileDto.CreateProfileRequest request = new ProfileDto.CreateProfileRequest();
            request.setUserId(userId);
            request.setFirstName("User_" + userId);
            request.setLastName("");
            request.setBio("");
            request.setPhone("");
            request.setRole("USER");
            return createProfile(request);
        }

        return mapToResponse(profile);
    }

    @Transactional
    public ProfileDto.ProfileResponse updateProfile(Long userId, ProfileDto.UpdateProfileRequest request) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        if (request.getFirstName() != null) profile.setFirstName(request.getFirstName());
        if (request.getLastName() != null) profile.setLastName(request.getLastName());
        if (request.getBio() != null) profile.setBio(request.getBio());
        if (request.getPhone() != null) profile.setPhone(request.getPhone());
        if (request.getDateOfBirth() != null) profile.setDateOfBirth(request.getDateOfBirth());

        profile.setUpdatedAt(LocalDateTime.now());

        Profile updatedProfile = profileRepository.save(profile);
        return mapToResponse(updatedProfile);
    }

    private ProfileDto.ProfileResponse mapToResponse(Profile profile) {
        ProfileDto.ProfileResponse response = new ProfileDto.ProfileResponse();
        response.setId(profile.getId());
        response.setUserId(profile.getUserId());
        response.setEmail(profile.getEmail());
        response.setFirstName(profile.getFirstName());
        response.setLastName(profile.getLastName());
        response.setBio(profile.getBio());
        response.setPhone(profile.getPhone());
        response.setDateOfBirth(profile.getDateOfBirth());
        response.setCreatedAt(profile.getCreatedAt());
        response.setUpdatedAt(profile.getUpdatedAt());
        response.setRole(profile.getRole());

        List<ProfileDto.ImageDto> imageDtos = new ArrayList<>();
        if (profile.getImages() != null) {
            imageDtos = profile.getImages().stream()
                    .map(this::convertToImageDto)
                    .collect(Collectors.toList());
        }
        response.setImages(imageDtos);
        return response;
    }

    private ProfileDto.ImageDto convertToImageDto(ProfileImage image) {
        ProfileDto.ImageDto dto = new ProfileDto.ImageDto();
        dto.setId(image.getId());
        dto.setImageName(image.getImageName());
        dto.setImageType(image.getImageType());
        dto.setFileSize(image.getFileSize());
        dto.setMain(image.isMain());
        dto.setUploadDate(image.getUploadDate());
        return dto;
    }

    @Transactional
    public void updateProfileEmail(Long userId, String email) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));
        profile.setEmail(email);
        profileRepository.save(profile);
        System.out.println("Updated email for user " + userId + " to " + email);
    }

    @Transactional
    public void updateProfileRole(Long userId, String role) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));
        profile.setRole(role);
        profileRepository.save(profile);
        System.out.println("Updated role for user " + userId + " to " + role);
    }

    @Transactional(readOnly = true)
    public ProfileDto.ProfileResponse getProfileWithImages(Long userId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        ProfileDto.ProfileResponse response = mapToResponse(profile);

        if (profile.getImages() != null && !profile.getImages().isEmpty()) {
            List<ProfileDto.ImageDto> imageDtos = profile.getImages().stream()
                    .map(this::convertToImageDto)
                    .collect(Collectors.toList());
            response.setImages(imageDtos);
        }

        return response;
    }
}