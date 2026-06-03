package com.example.userprofile.service;

import com.example.userprofile.dto.ProfileDto;
import com.example.userprofile.entity.Profile;
import com.example.userprofile.repository.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private ProfileService profileService;

    private ProfileDto.CreateProfileRequest createRequest;
    private Profile profile;

    @BeforeEach
    void setUp() {
        createRequest = new ProfileDto.CreateProfileRequest();
        createRequest.setUserId(1L);
        createRequest.setEmail("test@example.com");
        createRequest.setFirstName("Test");
        createRequest.setLastName("User");
        createRequest.setBio("Test bio");
        createRequest.setPhone("+123456789");
        createRequest.setRole("USER");

        profile = Profile.builder()
                .id(1L)
                .userId(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .bio("Test bio")
                .phone("+123456789")
                .role("USER")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createProfile_NewUser_Success() {
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(profileRepository.save(any(Profile.class))).thenReturn(profile);

        ProfileDto.ProfileResponse response = profileService.createProfile(createRequest);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("Test", response.getFirstName());
        assertEquals("USER", response.getRole());
        verify(profileRepository, times(1)).save(any(Profile.class));
    }

    @Test
    void createProfile_AlreadyExists_ReturnsExisting() {
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));

        ProfileDto.ProfileResponse response = profileService.createProfile(createRequest);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        verify(profileRepository, never()).save(any(Profile.class));
    }

    @Test
    void getProfileByUserId_Found_ReturnsProfile() {
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));

        ProfileDto.ProfileResponse response = profileService.getProfileByUserId(1L);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals("Test", response.getFirstName());
    }

    @Test
    void getProfileByUserId_NotFound_ReturnsNull() {
        when(profileRepository.findByUserId(999L)).thenReturn(Optional.empty());

        ProfileDto.ProfileResponse response = profileService.getProfileByUserId(999L);

        assertNull(response);
    }

    @Test
    void updateProfile_Success() {
        ProfileDto.UpdateProfileRequest updateRequest = new ProfileDto.UpdateProfileRequest();
        updateRequest.setFirstName("Updated");
        updateRequest.setLastName("Name");
        updateRequest.setBio("New bio");

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(Profile.class))).thenReturn(profile);

        ProfileDto.ProfileResponse response = profileService.updateProfile(1L, updateRequest);

        assertNotNull(response);
        verify(profileRepository, times(1)).save(any(Profile.class));
    }

    @Test
    void updateProfile_NotFound_ThrowsException() {
        ProfileDto.UpdateProfileRequest updateRequest = new ProfileDto.UpdateProfileRequest();
        updateRequest.setFirstName("Updated");

        when(profileRepository.findByUserId(999L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> profileService.updateProfile(999L, updateRequest));
    }
}