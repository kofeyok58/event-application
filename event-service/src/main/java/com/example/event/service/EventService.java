package com.example.event.service;

import com.example.event.dto.EventDto;
import com.example.event.entity.Application;
import com.example.event.entity.Event;
import com.example.event.repository.ApplicationRepository;
import com.example.event.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final ApplicationRepository applicationRepository;

    @Transactional
    public EventDto.EventResponse createEvent(EventDto.CreateEventRequest request, Long userId) {
        Event event = Event.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .type(request.getType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .location(request.getLocation())
                .maxParticipants(request.getMaxParticipants() != null ? request.getMaxParticipants() : 100)
                .currentParticipants(0)
                .isActive(true)
                .createdBy(userId)
                .build();

        Event savedEvent = eventRepository.save(event);
        return mapToEventResponse(savedEvent);
    }

    @Transactional(readOnly = true)
    public List<EventDto.EventResponse> getAllActiveEvents() {
        return eventRepository.findActiveFutureEvents()
                .stream()
                .map(this::mapToEventResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EventDto.EventResponse getEventById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
        return mapToEventResponse(event);
    }

    @Transactional
    public EventDto.EventResponse updateEvent(Long id, EventDto.UpdateEventRequest request) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));

        if (request.getTitle() != null) event.setTitle(request.getTitle());
        if (request.getDescription() != null) event.setDescription(request.getDescription());
        if (request.getType() != null) event.setType(request.getType());
        if (request.getStartDate() != null) event.setStartDate(request.getStartDate());
        if (request.getEndDate() != null) event.setEndDate(request.getEndDate());
        if (request.getLocation() != null) event.setLocation(request.getLocation());
        if (request.getMaxParticipants() != null) event.setMaxParticipants(request.getMaxParticipants());

        // Проверяем, изменился ли статус активности
        boolean wasActive = event.getIsActive();
        if (request.getIsActive() != null) {
            event.setIsActive(request.getIsActive());

            // Если мероприятие стало неактивным - отклоняем все ожидающие заявки
            if (wasActive && !request.getIsActive()) {
                rejectPendingApplicationsForEvent(id);
            }
        }

        Event updatedEvent = eventRepository.save(event);
        return mapToEventResponse(updatedEvent);
    }

    @Transactional
    public void rejectPendingApplicationsForEvent(Long eventId) {
        List<Application> pendingApplications = applicationRepository
                .findByEventIdAndStatus(eventId, Application.ApplicationStatus.PENDING);

        for (Application app : pendingApplications) {
            app.setStatus(Application.ApplicationStatus.REJECTED);
            app.setProcessedAt(LocalDateTime.now());
            app.setProcessedBy(0L); // System
        }
        applicationRepository.saveAll(pendingApplications);

        System.out.println("Rejected " + pendingApplications.size() + " pending applications for event " + eventId);
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));

        // Проверяем, активно ли мероприятие
        boolean wasActive = event.getIsActive();

        // Удаляем все связанные заявки
        long deletedApplicationsCount = 0;
        if (wasActive) {
            List<Application> applications = applicationRepository.findByEventId(id);
            deletedApplicationsCount = applications.size();
            if (deletedApplicationsCount > 0) {
                applicationRepository.deleteByEventId(id);
                System.out.println("Deleted " + deletedApplicationsCount + " applications for event " + id);
            }
        }

        // Удаляем мероприятие
        eventRepository.delete(event);

        System.out.println("Event deleted: " + id + ", associated applications deleted: " + deletedApplicationsCount);
    }

    private EventDto.EventResponse mapToEventResponse(Event event) {
        EventDto.EventResponse response = new EventDto.EventResponse();
        response.setId(event.getId());
        response.setTitle(event.getTitle());
        response.setDescription(event.getDescription());
        response.setType(event.getType());
        response.setStartDate(event.getStartDate());
        response.setEndDate(event.getEndDate());
        response.setLocation(event.getLocation());
        response.setMaxParticipants(event.getMaxParticipants());
        response.setCurrentParticipants(event.getCurrentParticipants());
        response.setIsActive(event.getIsActive());
        response.setCreatedBy(event.getCreatedBy());
        response.setCreatedAt(event.getCreatedAt());
        response.setUpdatedAt(event.getUpdatedAt());
        return response;
    }
}
