package com.example.event.controller;

import com.example.event.dto.EventDto;
import com.example.event.service.EventService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EventController {

    private final EventService eventService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MODERATOR')")
    public ResponseEntity<EventDto.EventResponse> createEvent(
            @RequestBody EventDto.CreateEventRequest request,
            HttpServletRequest httpRequest) {

        Long userId = (Long) httpRequest.getAttribute("userId");
        EventDto.EventResponse response = eventService.createEvent(request, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<EventDto.EventResponse>> getAllActiveEvents() {
        List<EventDto.EventResponse> events = eventService.getAllActiveEvents();
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventDto.EventResponse> getEventById(@PathVariable Long id) {
        EventDto.EventResponse event = eventService.getEventById(id);
        return ResponseEntity.ok(event);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventDto.EventResponse> updateEvent(
            @PathVariable Long id,
            @RequestBody EventDto.UpdateEventRequest request) {
        EventDto.EventResponse response = eventService.updateEvent(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEvent(@PathVariable Long id, HttpServletRequest httpRequest) {

        String userRole = (String) httpRequest.getAttribute("userRole");
        if (!"ADMIN".equals(userRole) && !"MODERATOR".equals(userRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }

        try {
            EventDto.EventResponse event = eventService.getEventById(id);

            // Удаляем мероприятие и связанные заявки
            eventService.deleteEvent(id);

            String message = String.format("Мероприятие \"%s\" успешно удалено. Все связанные заявки удалены.",
                    event.getTitle());

            return ResponseEntity.ok().body(java.util.Map.of("message", message));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Ошибка удаления мероприятия: " + e.getMessage());
        }
    }
}
