package com.example.event.repository;

import com.example.event.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByIsActiveTrueOrderByStartDateAsc();
    List<Event> findByCreatedByOrderByCreatedAtDesc(Long createdBy);

    @Query("SELECT e FROM Event e WHERE e.isActive = true AND e.startDate > CURRENT_TIMESTAMP ORDER BY e.startDate ASC")
    List<Event> findActiveFutureEvents();
}
