package com.example.userprofile.service;

import com.example.userprofile.dto.ProfileDto;
import com.example.userprofile.entity.Profile;
import com.example.userprofile.entity.ProfileImage;
import com.example.userprofile.repository.ProfileImageRepository;
import com.example.userprofile.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ImageService {

    private final ProfileRepository profileRepository;
    private final ProfileImageRepository imageRepository;

    @Value("${app.image.max-count:5}")
    private int maxImageCount;

    @Transactional
    public ProfileDto.ImageDto uploadImage(Long userId, MultipartFile file) throws IOException {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        // Проверка максимального количества изображений
        int currentImageCount = imageRepository.countByProfileId(profile.getId());
        if (currentImageCount >= maxImageCount) {
            throw new RuntimeException("Maximum number of images (" + maxImageCount + ") reached");
        }

        // Проверка размера файла (5MB максимум)
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new RuntimeException("File size exceeds 5MB limit");
        }

        // Проверка типа файла
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("Only image files are allowed");
        }

        ProfileImage image = ProfileImage.builder()
                .profile(profile)
                .imageName(file.getOriginalFilename())
                .imageType(contentType)
                .imageData(file.getBytes())
                .fileSize(file.getSize())
                .isMain(currentImageCount == 0) // Первое изображение становится основным
                .build();

        ProfileImage savedImage = imageRepository.save(image);
        return mapToImageDto(savedImage);
    }

    @Transactional(readOnly = true)
    public byte[] getImageData(Long userId, Long imageId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        ProfileImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found: " + imageId));

        if (!image.getProfile().getId().equals(profile.getId())) {
            throw new RuntimeException("Image does not belong to this profile");
        }

        return image.getImageData();
    }

    @Transactional(readOnly = true)
    public List<ProfileDto.ImageDto> getImagesByProfileId(Long profileId) {
        List<ProfileImage> images = imageRepository.findByProfileIdOrderByIsMainDescUploadDateAsc(profileId);
        return images.stream()
                .map(this::mapToImageDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void setMainImage(Long userId, Long imageId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        // Сначала сбрасываем текущее главное
        Optional<ProfileImage> currentMain = imageRepository.findByProfileIdAndIsMainTrue(profile.getId());
        if (currentMain.isPresent()) {
            currentMain.get().setMain(false);
            imageRepository.save(currentMain.get());  // Важно: сохраняем
            System.out.println("Reset main image: " + currentMain.get().getId());
        }

        // Устанавливаем новое главное
        ProfileImage newMain = imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found: " + imageId));

        if (!newMain.getProfile().getId().equals(profile.getId())) {
            throw new RuntimeException("Image does not belong to this profile");
        }

        newMain.setMain(true);
        imageRepository.save(newMain);  // Сохраняем
        imageRepository.flush();  // Принудительно сбрасываем в БД

        System.out.println("New main image set: " + imageId);

        // Проверяем результат
        ProfileImage check = imageRepository.findById(imageId).get();
        System.out.println("Verification - Image " + imageId + " isMain: " + check.isMain());
    }

    @Transactional
    public void deleteImage(Long userId, Long imageId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));

        ProfileImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found: " + imageId));

        if (!image.getProfile().getId().equals(profile.getId())) {
            throw new RuntimeException("Image does not belong to this profile");
        }

        // Если удаляем основное изображение, назначаем новое основное
        boolean wasMain = image.isMain();
        imageRepository.delete(image);

        if (wasMain) {
            // Назначаем первое изображение основным
            imageRepository.findFirstByProfileIdOrderByUploadDateAsc(profile.getId())
                    .ifPresent(firstImage -> {
                        firstImage.setMain(true);
                        imageRepository.save(firstImage);
                    });
        }
    }

    private ProfileDto.ImageDto mapToImageDto(ProfileImage image) {
        ProfileDto.ImageDto dto = new ProfileDto.ImageDto();
        dto.setId(image.getId());
        dto.setImageName(image.getImageName());
        dto.setImageType(image.getImageType());
        dto.setFileSize(image.getFileSize());
        dto.setMain(image.isMain());
        dto.setUploadDate(image.getUploadDate());
        return dto;
    }
}