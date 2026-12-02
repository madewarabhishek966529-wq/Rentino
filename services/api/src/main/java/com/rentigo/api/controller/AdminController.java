package com.rentigo.api.controller;

import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import com.rentigo.api.service.VehicleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final VehicleService vehicleService;

    public AdminController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping("/vehicles/{vehicleId}/approve")
    public ResponseEntity<VehicleDto> approveVehicle(@PathVariable UUID vehicleId,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        VehicleDto vehicle = vehicleService.getVehicleById(vehicleId);
        // In a full implementation, this would update listing status to ACTIVE
        // and record the admin action in audit log
        return ResponseEntity.ok(vehicle);
    }

    @PostMapping("/vehicles/{vehicleId}/reject")
    public ResponseEntity<VehicleDto> rejectVehicle(@PathVariable UUID vehicleId,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        VehicleDto vehicle = vehicleService.getVehicleById(vehicleId);
        return ResponseEntity.ok(vehicle);
    }
}