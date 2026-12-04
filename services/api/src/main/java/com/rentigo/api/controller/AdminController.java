package com.rentigo.api.controller;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.entity.OwnerProfile;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.OwnerProfileRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.VehicleRepository;
import com.rentigo.api.service.AuditService;
import com.rentigo.api.service.OwnerService;
import com.rentigo.api.service.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final VehicleService vehicleService;
    private final OwnerService ownerService;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public AdminController(VehicleService vehicleService,
                           OwnerService ownerService,
                           VehicleRepository vehicleRepository,
                           BookingRepository bookingRepository,
                           OwnerProfileRepository ownerProfileRepository,
                           UserRepository userRepository,
                           AuditService auditService) {
        this.vehicleService = vehicleService;
        this.ownerService = ownerService;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        long totalVehicles = vehicleRepository.count();
        long pendingVehicles = vehicleRepository.findByListingStatus(ListingStatus.PENDING_REVIEW).size();
        long totalBookings = bookingRepository.count();
        long confirmedBookings = bookingRepository.countByStatus("CONFIRMED");
        long cancelledBookings = bookingRepository.countByStatus("CANCELLED");

        return ResponseEntity.ok(Map.of(
                "totalVehicles", totalVehicles,
                "pendingVerifications", pendingVehicles,
                "totalBookings", totalBookings,
                "confirmedBookings", confirmedBookings,
                "cancelledBookings", cancelledBookings
        ));
    }

    @GetMapping("/verifications")
    public ResponseEntity<Map<String, Object>> getVerifications() {
        List<VehicleDto> pendingVehicles = vehicleService.getVehiclesByStatus(ListingStatus.PENDING_REVIEW);
        List<Map<String, Object>> pendingOwners = ownerProfileRepository.findAll().stream()
                .filter(p -> p.getVerificationStatus() == OwnerProfile.VerificationStatus.PENDING)
                .map(p -> Map.<String, Object>of(
                        "id", p.getId(),
                        "userId", p.getUser().getId(),
                        "fullName", p.getUser().getFullName(),
                        "email", p.getUser().getEmail(),
                        "verificationStatus", p.getVerificationStatus().name()
                ))
                .toList();
        return ResponseEntity.ok(Map.of(
                "pendingVehicles", pendingVehicles,
                "pendingOwners", pendingOwners
        ));
    }

    @PostMapping("/vehicles/{vehicleId}/approve")
    public ResponseEntity<VehicleDto> approveVehicle(@PathVariable UUID vehicleId,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(vehicleService.moderateVehicle(vehicleId, ListingStatus.ACTIVE, userDetails.getUsername()));
    }

    @PostMapping("/vehicles/{vehicleId}/reject")
    public ResponseEntity<VehicleDto> rejectVehicle(@PathVariable UUID vehicleId,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(vehicleService.moderateVehicle(vehicleId, ListingStatus.REJECTED, userDetails.getUsername()));
    }

    @PostMapping("/owners/{profileId}/approve")
    public ResponseEntity<Map<String, Object>> approveOwner(@PathVariable UUID profileId,
                                                            @AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Admin not found"));
        OwnerProfile profile = ownerService.updateVerificationStatus(
                profileId, OwnerProfile.VerificationStatus.APPROVED, admin.getId());
        return ResponseEntity.ok(Map.of("id", profile.getId(), "verificationStatus", profile.getVerificationStatus().name()));
    }

    @PostMapping("/users/{userId}/suspend")
    public ResponseEntity<Map<String, Object>> suspendUser(@PathVariable UUID userId,
                                                           @AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Admin not found"));

        // Prevent admin from suspending themselves
        if (admin.getId().equals(userId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_SUSPEND_SELF", "Cannot suspend your own account");
        }

        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        target.setStatus(User.UserStatus.SUSPENDED);
        userRepository.save(target);
        auditService.logAction(admin.getId(), "USER_SUSPENDED", "USER", userId, "{}");
        return ResponseEntity.ok(Map.of("id", target.getId(), "status", target.getStatus().name()));
    }
}
