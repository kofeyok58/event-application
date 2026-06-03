package com.example.event.service;

import com.example.event.dto.EventDto;
import com.example.event.entity.Event;
import com.example.event.repository.ApplicationRepository;
import com.example.event.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @InjectMocks
    private EventService eventService;

    private EventDto.CreateEventRequest createRequest;
    private Event event;

    @BeforeEach
    void setUp() {
        createRequest = new EventDto.CreateEventRequest();
        createRequest.setTitle("Test Conference");
        createRequest.setType("conference");
        createRequest.setDescription("Test Description");
        createRequest.setStartDate(LocalDateTime.now().plusDays(7));
        createRequest.setLocation("Moscow");
        createRequest.setMaxParticipants(100);

        event = Event.builder()
                .id(1L)
                .title("Test Conference")
                .type("conference")
                .description("Test Description")
                .startDate(LocalDateTime.now().plusDays(7))
                .location("Vladivostok")
                .maxParticipants(100)
                .currentParticipants(0)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createEvent_Success() {
        when(eventRepository.save(any(Event.class))).thenReturn(event);

        EventDto.EventResponse response = eventService.createEvent(createRequest, 1L);

        assertNotNull(response);
        assertEquals("Test Conference", response.getTitle());
        assertEquals("conference", response.getType());
        assertEquals(0, response.getCurrentParticipants());
        assertTrue(response.getIsActive());
        verify(eventRepository, times(1)).save(any(Event.class));
    }

    @Test
    void getAllActiveEvents_ReturnsList() {
        when(eventRepository.findActiveFutureEvents()).thenReturn(Arrays.asList(event));

        List<EventDto.EventResponse> events = eventService.getAllActiveEvents();

        assertNotNull(events);
        assertEquals(1, events.size());
        assertEquals("Test Conference", events.get(0).getTitle());
    }

    @Test
    void getEventById_Found_ReturnsEvent() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        EventDto.EventResponse response = eventService.getEventById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Conference", response.getTitle());
    }

    @Test
    void getEventById_NotFound_ThrowsException() {
        when(eventRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> eventService.getEventById(999L));
    }

    @Test
    void updateEvent_Success() {
        EventDto.UpdateEventRequest updateRequest = new EventDto.UpdateEventRequest();
        updateRequest.setTitle("Updated Conference");
        updateRequest.setDescription("Updated Description");

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventRepository.save(any(Event.class))).thenReturn(event);

        EventDto.EventResponse response = eventService.updateEvent(1L, updateRequest);

        assertNotNull(response);
        verify(eventRepository, times(1)).save(any(Event.class));
    }

    @Test
    void deleteEvent_CallsRepositoryDelete() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        doNothing().when(eventRepository).delete(any(Event.class));

        eventService.deleteEvent(1L);

        verify(eventRepository, times(1)).delete(event);
    }
}