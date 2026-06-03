package com.example.event.controller;

import com.example.event.dto.EventDto;
import com.example.event.service.ApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<EventDto.ApplicationResponse> createApplication(
            HttpServletRequest request,
            @RequestBody EventDto.CreateApplicationRequest applicationRequest) {

        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        EventDto.ApplicationResponse response = applicationService.createApplication(userId, applicationRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/my")
    public ResponseEntity<List<EventDto.ApplicationResponse>> getMyApplications(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<EventDto.ApplicationResponse> applications = applicationService.getUserApplications(userId);
        return ResponseEntity.ok(applications);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MODERATOR')")
    public ResponseEntity<EventDto.ApplicationResponse> updateApplicationStatus(
            @PathVariable Long id,
            HttpServletRequest request,
            @RequestBody EventDto.UpdateApplicationRequest updateRequest) {

        Long moderatorId = (Long) request.getAttribute("userId");
        EventDto.ApplicationResponse response = applicationService.updateApplicationStatus(id, moderatorId, updateRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<EventDto.ApplicationResponse>> getAllApplications(
            HttpServletRequest request) {

        String role = (String) request.getAttribute("userRole");
        if (!"ADMIN".equals(role) && !"MODERATOR".equals(role)) {
            return ResponseEntity.status(403).build();
        }

        List<EventDto.ApplicationResponse> applications = applicationService.getAllApplications();
        return ResponseEntity.ok(applications);
    }

    @GetMapping("/active")
    public ResponseEntity<List<EventDto.ApplicationResponse>> getActiveApplications() {
        List<EventDto.ApplicationResponse> applications = applicationService.getActiveApplications();
        return ResponseEntity.ok(applications);
    }
}