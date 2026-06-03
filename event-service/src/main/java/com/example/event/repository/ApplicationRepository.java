package com.example.event.repository;

import com.example.event.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByUserIdOrderByAppliedAtDesc(Long userId);
    List<Application> findByEventIdOrderByAppliedAtAsc(Long eventId);
    Optional<Application> findByEventIdAndUserId(Long eventId, Long userId);
    List<Application> findByEventIdAndStatusOrderByAppliedAtAsc(Long eventId, Application.ApplicationStatus status);
    long countByEventIdAndStatus(Long eventId, Application.ApplicationStatus status);


    @Modifying
    @Transactional
    @Query("DELETE FROM Application a WHERE a.eventId = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
    List<Application> findByStatus(Application.ApplicationStatus applicationStatus);

    List<Application> findByEventIdAndStatus(Long eventId, Application.ApplicationStatus status);

    List<Application> findByEventId(java.lang.Long id);
}
