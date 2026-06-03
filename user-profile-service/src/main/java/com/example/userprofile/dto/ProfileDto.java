package com.example.userprofile.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

public class ProfileDto {

    @Data
    public static class CreateProfileRequest {
        private Long userId;
        private String email;
        private String firstName;
        private String lastName;
        private String bio;
        private String phone;
        private String role;
        private LocalDateTime dateOfBirth;
    }

    @Data
    public static class UpdateProfileRequest {
        private String firstName;
        private String lastName;
        private String bio;
        private String phone;
        private LocalDateTime dateOfBirth;
    }

    @Data
    public static class ProfileResponse {
        private Long id;
        private Long userId;
        private String email;
        private String firstName;
        private String lastName;
        private String bio;
        private String phone;
        private String role;
        private LocalDateTime dateOfBirth;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private List<ImageDto> images;


    }

    @Data
    public static class ImageDto {
        private Long id;
        private String imageName;
        private String imageType;
        private Long fileSize;
        private boolean isMain;
        private LocalDateTime uploadDate;
    }

    @Data
    public static class UploadImageRequest {
        private Long userId;
    }

    @Data
    public static class SetMainImageRequest {
        private Long imageId;
    }
}
