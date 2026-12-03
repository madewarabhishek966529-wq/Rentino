package com.rentigo.api.controller;

import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.service.VehicleService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicles")
public class PublicVehicleController {

    private final VehicleService vehicleService;

    public PublicVehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    public ResponseEntity<Page<VehicleDto>> searchVehicles(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) Integer seats,
            @RequestParam(required = false) String transmission,
            @RequestParam(required = false) String fuel,
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startAt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endAt,
            @PageableDefault(size = 20) Pageable pageable) {
        String effectiveType = vehicleType != null ? vehicleType : type;
        String effectiveFuel = fuelType != null ? fuelType : fuel;
        Page<VehicleDto> result = vehicleService.searchVehicles(
                city, effectiveType, seats, transmission, effectiveFuel,
                minPrice, maxPrice, startAt, endAt, pageable
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{vehicleId}")
    public ResponseEntity<VehicleDto> getVehicle(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(vehicleService.getPublicVehicleById(vehicleId));
    }
}
