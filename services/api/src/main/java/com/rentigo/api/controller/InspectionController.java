package com.rentigo.api.controller;

import com.rentigo.api.entity.PickupReturnInspection;
import com.rentigo.api.service.InspectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings/{bookingId}/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> recordInspection(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID bookingId,
            @RequestParam PickupReturnInspection.InspectionType type,
            @RequestParam(required = false) Integer odometerKm,
            @RequestParam(required = false) String fuelLevel,
            @RequestParam(required = false) String notes) {
        PickupReturnInspection inspection = inspectionService.recordInspection(
                bookingId, userDetails.getUsername(), type, odometerKm, fuelLevel, notes);
        return ResponseEntity.ok(toMap(inspection));
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getInspections(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID bookingId) {
        return ResponseEntity.ok(inspectionService.getInspectionsForBooking(bookingId, userDetails.getUsername())
                .stream().map(this::toMap).toList());
    }

    private Map<String, Object> toMap(PickupReturnInspection i) {
        return Map.of(
                "id", i.getId(),
                "bookingId", i.getBooking().getId(),
                "inspectionType", i.getInspectionType().name(),
                "odometerKm", i.getOdometerKm() != null ? i.getOdometerKm() : 0,
                "fuelLevel", i.getFuelLevel() != null ? i.getFuelLevel() : "",
                "notes", i.getNotes() != null ? i.getNotes() : "",
                "completedAt", i.getCompletedAt()
        );
    }
}
