package com.example.userprofile.controller;

import com.example.userprofile.dto.ProfileDto;
import com.example.userprofile.entity.Profile;
import com.example.userprofile.repository.ProfileRepository;
import com.example.userprofile.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/profile/{userId}/images")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ImageController {

    private final ImageService imageService;
    private final ProfileRepository profileRepository;  // ← ДОБАВЬТЕ

    @PostMapping
    public ResponseEntity<ProfileDto.ImageDto> uploadImage(
            @PathVariable Long userId,
            @RequestParam("file") MultipartFile file) throws IOException {

        System.out.println("=== Uploading image for userId: " + userId);
        System.out.println("File name: " + file.getOriginalFilename());
        System.out.println("File size: " + file.getSize());

        ProfileDto.ImageDto image = imageService.uploadImage(userId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(image);
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<byte[]> getImage(
            @PathVariable Long userId,
            @PathVariable Long imageId) {

        byte[] imageData = imageService.getImageData(userId, imageId);
        String contentType = detectContentType(imageData);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(imageData);
    }

    @PutMapping("/{imageId}/main")
    public ResponseEntity<Void> setMainImage(
            @PathVariable Long userId,
            @PathVariable Long imageId) {

        System.out.println("=== Setting main image for userId: " + userId + ", imageId: " + imageId);
        imageService.setMainImage(userId, imageId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @PathVariable Long userId,
            @PathVariable Long imageId) {

        System.out.println("=== Deleting image for userId: " + userId + ", imageId: " + imageId);
        imageService.deleteImage(userId, imageId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<ProfileDto.ImageDto>> getImages(@PathVariable Long userId) {
        System.out.println("=== Getting all images for userId: " + userId);

        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        List<ProfileDto.ImageDto> images = imageService.getImagesByProfileId(profile.getId());
        return ResponseEntity.ok(images);
    }

    private String detectContentType(byte[] imageData) {
        if (imageData.length > 4) {
            if (imageData[0] == (byte)0xFF && imageData[1] == (byte)0xD8) {
                return "image/jpeg";
            }
            if (imageData[0] == (byte)0x89 && imageData[1] == (byte)0x50) {
                return "image/png";
            }
            if (imageData[0] == (byte)0x47 && imageData[1] == (byte)0x49 && imageData[2] == (byte)0x46) {
                return "image/gif";
            }
        }
        return "image/jpeg";
    }
}