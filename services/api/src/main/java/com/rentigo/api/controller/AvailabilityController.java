package com.rentigo.api.controller;

import com.rentigo.api.dto.AvailabilityCheckRequest;
import com.rentigo.api.dto.AvailabilityCheckResponse;
import com.rentigo.api.service.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PostMapping("/check")
    public ResponseEntity<AvailabilityCheckResponse> checkAvailability(
            @Valid @RequestBody AvailabilityCheckRequest request) {
        AvailabilityCheckResponse response = availabilityService.checkAvailability(request);
        return ResponseEntity.ok(response);
    }
}