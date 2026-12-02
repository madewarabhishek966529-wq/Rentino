package com.rentigo.api.controller;

import com.rentigo.api.entity.PickupReturnInspection;
import com.rentigo.api.service.InspectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings/{bookingId}/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public ResponseEntity<PickupReturnInspection> recordInspection(@PathVariable UUID bookingId,
                                                                   @RequestParam PickupReturnInspection.InspectionType type,
                                                                   @RequestParam(required = false) Integer odometerKm,
                                                                   @RequestParam(required = false) String fuelLevel,
                                                                   @RequestParam(required = false) String notes) {
        PickupReturnInspection inspection = inspectionService.recordInspection(bookingId, type, odometerKm, fuelLevel, notes);
        return ResponseEntity.ok(inspection);
    }
}