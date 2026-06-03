package com.example.event.dto;

import lombok.Data;
import java.time.LocalDateTime;

public class EventDto {

    @Data
    public static class CreateEventRequest {
        private String title;
        private String description;
        private String type;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private String location;
        private Integer maxParticipants;
    }

    @Data
    public static class UpdateEventRequest {
        private String title;
        private String description;
        private String type;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private String location;
        private Integer maxParticipants;
        private Boolean isActive;
    }

    @Data
    public static class EventResponse {
        private Long id;
        private String title;
        private String description;
        private String type;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private String location;
        private Integer maxParticipants;
        private Integer currentParticipants;
        private Boolean isActive;
        private Long createdBy;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    public static class CreateApplicationRequest {
        private Long eventId;
        private String comment;
    }

    @Data
    public static class UpdateApplicationRequest {
        private String status; // "APPROVED" или "REJECTED"
        private String comment;
    }

    @Data
    public static class ApplicationResponse {
        private Long id;
        private Long eventId;
        private String eventTitle;
        private Long userId;
        private String comment;
        private String status;
        private LocalDateTime appliedAt;
        private LocalDateTime processedAt;
        private Long processedBy;
    }
}
