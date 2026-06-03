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
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final EventRepository eventRepository;

    @Transactional
    public EventDto.ApplicationResponse createApplication(Long userId, EventDto.CreateApplicationRequest request) {

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));


        if (!event.getIsActive()) {
            throw new RuntimeException("Мероприятие не активно");
        }

        if (applicationRepository.findByEventIdAndUserId(request.getEventId(), userId).isPresent()) {
            throw new RuntimeException("Вы уже подали заявку на это мероприятие");
        }

        if (event.getMaxParticipants() != null &&
                event.getCurrentParticipants() >= event.getMaxParticipants()) {
            throw new RuntimeException("Все места заняты");
        }

        Application application = Application.builder()
                .eventId(request.getEventId())
                .userId(userId)
                .comment(request.getComment())
                .status(Application.ApplicationStatus.PENDING)
                .build();

        Application savedApplication = applicationRepository.save(application);

        event.setCurrentParticipants(event.getCurrentParticipants() + 1);
        eventRepository.save(event);

        return mapToApplicationResponse(savedApplication, event);
    }

    @Transactional(readOnly = true)
    public List<EventDto.ApplicationResponse> getUserApplications(Long userId) {
        List<Application> applications = applicationRepository.findByUserIdOrderByAppliedAtDesc(userId);
        return applications.stream()
                .map(app -> {
                    Event event = eventRepository.findById(app.getEventId()).orElse(null);
                    return mapToApplicationResponse(app, event);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EventDto.ApplicationResponse> getEventApplications(Long eventId) {
        List<Application> applications = applicationRepository.findByEventIdOrderByAppliedAtAsc(eventId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));

        return applications.stream()
                .map(app -> mapToApplicationResponse(app, event))
                .collect(Collectors.toList());
    }

    @Transactional
    public EventDto.ApplicationResponse updateApplicationStatus(
            Long applicationId,
            Long moderatorId,
            EventDto.UpdateApplicationRequest request) {

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Заявка не найдена"));


        try {
            Application.ApplicationStatus status = Application.ApplicationStatus.valueOf(request.getStatus());
            application.setStatus(status);
            application.setProcessedAt(LocalDateTime.now());
            application.setProcessedBy(moderatorId);

            Application updatedApplication = applicationRepository.save(application);

            if (status == Application.ApplicationStatus.REJECTED) {
                Event event = eventRepository.findById(application.getEventId())
                        .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
                event.setCurrentParticipants(Math.max(0, event.getCurrentParticipants() - 1));
                eventRepository.save(event);
            }

            Event event = eventRepository.findById(application.getEventId()).orElse(null);
            return mapToApplicationResponse(updatedApplication, event);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Неверный статус заявки");
        }
    }

    private EventDto.ApplicationResponse mapToApplicationResponse(Application application, Event event) {
        EventDto.ApplicationResponse response = new EventDto.ApplicationResponse();
        response.setId(application.getId());
        response.setEventId(application.getEventId());
        response.setEventTitle(event != null ? event.getTitle() : "Мероприятие удалено");
        response.setUserId(application.getUserId());
        response.setComment(application.getComment());
        response.setStatus(application.getStatus().name());
        response.setAppliedAt(application.getAppliedAt());
        response.setProcessedAt(application.getProcessedAt());
        response.setProcessedBy(application.getProcessedBy());
        return response;
    }

    @Transactional(readOnly = true)
    public List<EventDto.ApplicationResponse> getAllApplications() {
        List<Application> applications = applicationRepository.findAll();
        return applications.stream()
                .map(app -> {
                    Event event = eventRepository.findById(app.getEventId()).orElse(null);
                    return mapToApplicationResponse(app, event);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EventDto.ApplicationResponse> getActiveApplications() {
        List<Application> applications = applicationRepository.findByStatus(Application.ApplicationStatus.PENDING);
        return applications.stream()
                .map(app -> {
                    Event event = eventRepository.findById(app.getEventId()).orElse(null);
                    return mapToApplicationResponse(app, event);
                })
                .collect(Collectors.toList());
    }
}
