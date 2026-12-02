package com.rentigo.api.controller;

import com.rentigo.api.dto.CreateVehicleRequest;
import com.rentigo.api.dto.UpdateVehicleRequest;
import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.service.OwnerService;
import com.rentigo.api.service.VehicleService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/owner")
public class OwnerController {

    private final OwnerService ownerService;
    private final VehicleService vehicleService;

    public OwnerController(OwnerService ownerService, VehicleService vehicleService) {
        this.ownerService = ownerService;
        this.vehicleService = vehicleService;
    }

    @PostMapping("/profile")
    public ResponseEntity<Void> createOwnerProfile(@AuthenticationPrincipal UserDetails userDetails,
                                                   @RequestParam String payoutProviderRef) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        ownerService.createOwnerProfile(userId, payoutProviderRef);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/vehicles")
    public ResponseEntity<VehicleDto> createVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                                    @RequestBody CreateVehicleRequest request) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        VehicleDto vehicle = vehicleService.createVehicle(userId, request);
        return ResponseEntity.ok(vehicle);
    }

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleDto>> getMyVehicles(@AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        List<VehicleDto> vehicles = vehicleService.getOwnerVehicles(userId);
        return ResponseEntity.ok(vehicles);
    }

    @GetMapping("/vehicles/{vehicleId}")
    public ResponseEntity<VehicleDto> getVehicle(@PathVariable UUID vehicleId) {
        VehicleDto vehicle = vehicleService.getVehicleById(vehicleId);
        return ResponseEntity.ok(vehicle);
    }

    @PatchMapping("/vehicles/{vehicleId}")
    public ResponseEntity<VehicleDto> updateVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                                    @PathVariable UUID vehicleId,
                                                    @RequestBody UpdateVehicleRequest request) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        VehicleDto vehicle = vehicleService.updateVehicle(vehicleId, userId, request);
        return ResponseEntity.ok(vehicle);
    }

    @DeleteMapping("/vehicles/{vehicleId}")
    public ResponseEntity<Void> deleteVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                              @PathVariable UUID vehicleId) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        vehicleService.deleteVehicle(vehicleId, userId);
        return ResponseEntity.noContent().build();
    }
}