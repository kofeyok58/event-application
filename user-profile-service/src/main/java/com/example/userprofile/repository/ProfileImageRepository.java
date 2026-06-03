package com.example.userprofile.repository;

import com.example.userprofile.entity.ProfileImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProfileImageRepository extends JpaRepository<ProfileImage, Long> {
    List<ProfileImage> findByProfileId(Long profileId);

    @Query("SELECT COUNT(p) FROM ProfileImage p WHERE p.profile.id = :profileId")
    int countByProfileId(Long profileId);

    Optional<ProfileImage> findByProfileIdAndIsMainTrue(Long profileId);

    void deleteByProfileIdAndId(Long profileId, Long imageId);

    List<ProfileImage> findByProfileIdOrderByIsMainDescUploadDateAsc(Long profileId);

    Optional<ProfileImage> findFirstByProfileIdOrderByUploadDateAsc(Long profileId);
}