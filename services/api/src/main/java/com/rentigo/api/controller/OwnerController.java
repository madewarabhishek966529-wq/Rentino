package com.rentigo.api.controller;

import com.rentigo.api.dto.BookingResponse;
import com.rentigo.api.dto.CreateVehicleRequest;
import com.rentigo.api.dto.UpdateVehicleRequest;
import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.entity.OwnerProfile;
import com.rentigo.api.entity.VehicleBlackout;
import com.rentigo.api.entity.VehicleDocument;
import com.rentigo.api.entity.VehicleImage;
import com.rentigo.api.service.BookingService;
import com.rentigo.api.service.OwnerService;
import com.rentigo.api.service.VehicleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/owner")
public class OwnerController {

    private final OwnerService ownerService;
    private final VehicleService vehicleService;
    private final BookingService bookingService;

    public OwnerController(OwnerService ownerService,
                           VehicleService vehicleService,
                           BookingService bookingService) {
        this.ownerService = ownerService;
        this.vehicleService = vehicleService;
        this.bookingService = bookingService;
    }

    @PostMapping("/profile")
    public ResponseEntity<Map<String, Object>> createOwnerProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody(required = false) OwnerProfileRequest body,
            @RequestParam(required = false) String payoutProviderRef) {
        String ref = body != null && body.payoutProviderRef() != null ? body.payoutProviderRef() : payoutProviderRef;
        OwnerProfile profile = ownerService.createOwnerProfile(userDetails.getUsername(), ref);
        return ResponseEntity.ok(Map.of(
                "id", profile.getId(),
                "verificationStatus", profile.getVerificationStatus().name()
        ));
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getOwnerProfile(@AuthenticationPrincipal UserDetails userDetails) {
        OwnerProfile profile = ownerService.getOwnerProfileByEmail(userDetails.getUsername());
        return ResponseEntity.ok(Map.of(
                "id", profile.getId(),
                "verificationStatus", profile.getVerificationStatus().name(),
                "payoutProviderRef", profile.getPayoutProviderRef() != null ? profile.getPayoutProviderRef() : ""
        ));
    }

    @PostMapping("/vehicles")
    public ResponseEntity<VehicleDto> createVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                                    @Valid @RequestBody CreateVehicleRequest request) {
        return ResponseEntity.ok(vehicleService.createVehicle(userDetails.getUsername(), request));
    }

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleDto>> getMyVehicles(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(vehicleService.getOwnerVehicles(userDetails.getUsername()));
    }

    @GetMapping("/vehicles/{vehicleId}")
    public ResponseEntity<VehicleDto> getVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                                 @PathVariable UUID vehicleId) {
        return ResponseEntity.ok(vehicleService.getOwnerVehicleById(vehicleId, userDetails.getUsername()));
    }

    @PatchMapping("/vehicles/{vehicleId}")
    public ResponseEntity<VehicleDto> updateVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                                    @PathVariable UUID vehicleId,
                                                    @Valid @RequestBody UpdateVehicleRequest request) {
        return ResponseEntity.ok(vehicleService.updateVehicle(vehicleId, userDetails.getUsername(), request));
    }

    @DeleteMapping("/vehicles/{vehicleId}")
    public ResponseEntity<Void> deleteVehicle(@AuthenticationPrincipal UserDetails userDetails,
                                              @PathVariable UUID vehicleId) {
        vehicleService.deleteVehicle(vehicleId, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/vehicles/{vehicleId}/images")
    public ResponseEntity<Map<String, Object>> addImage(@AuthenticationPrincipal UserDetails userDetails,
                                                        @PathVariable UUID vehicleId,
                                                        @Valid @RequestBody AddImageRequest request) {
        VehicleImage image = vehicleService.addVehicleImage(
                vehicleId, userDetails.getUsername(), request.storageKey(), request.displayOrder());
        return ResponseEntity.ok(Map.of("id", image.getId(), "storageKey", image.getStorageKey()));
    }

    @PostMapping("/vehicles/{vehicleId}/documents")
    public ResponseEntity<Map<String, Object>> addDocument(@AuthenticationPrincipal UserDetails userDetails,
                                                           @PathVariable UUID vehicleId,
                                                           @Valid @RequestBody AddDocumentRequest request) {
        VehicleDocument doc = vehicleService.addVehicleDocument(
                vehicleId, userDetails.getUsername(), request.documentType(), request.privateStorageKey());
        return ResponseEntity.ok(Map.of("id", doc.getId(), "reviewStatus", doc.getReviewStatus().name()));
    }

    @PostMapping("/vehicles/{vehicleId}/blackouts")
    public ResponseEntity<Map<String, Object>> addBlackout(@AuthenticationPrincipal UserDetails userDetails,
                                                           @PathVariable UUID vehicleId,
                                                           @Valid @RequestBody AddBlackoutRequest request) {
        VehicleBlackout blackout = vehicleService.addBlackout(
                vehicleId, userDetails.getUsername(), request.startsAt(), request.endsAt(), request.reason());
        return ResponseEntity.ok(Map.of(
                "id", blackout.getId(),
                "startsAt", blackout.getStartsAt(),
                "endsAt", blackout.getEndsAt(),
                "reason", blackout.getReason() != null ? blackout.getReason() : ""
        ));
    }

    @GetMapping("/vehicles/{vehicleId}/blackouts")
    public ResponseEntity<List<Map<String, Object>>> getBlackouts(@AuthenticationPrincipal UserDetails userDetails,
                                                                  @PathVariable UUID vehicleId) {
        List<Map<String, Object>> list = vehicleService.getBlackouts(vehicleId, userDetails.getUsername()).stream()
                .map(b -> Map.<String, Object>of(
                        "id", b.getId(),
                        "startsAt", b.getStartsAt(),
                        "endsAt", b.getEndsAt(),
                        "reason", b.getReason() != null ? b.getReason() : ""
                ))
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/bookings")
    public ResponseEntity<Page<BookingResponse>> getOwnerBookings(@AuthenticationPrincipal UserDetails userDetails,
                                                                  @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(bookingService.getOwnerBookings(userDetails.getUsername(), pageable));
    }

    public record OwnerProfileRequest(String payoutProviderRef) {}
    public record AddImageRequest(@NotBlank String storageKey, Integer displayOrder) {}
    public record AddDocumentRequest(@NotBlank String documentType, @NotBlank String privateStorageKey) {}
    public record AddBlackoutRequest(@NotNull Instant startsAt, @NotNull Instant endsAt, String reason) {}
}
