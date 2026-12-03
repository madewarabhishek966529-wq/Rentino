package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.entity.Booking;
import com.rentigo.api.entity.PickupReturnInspection;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.BookingRepository;
import com.rentigo.api.repository.PickupReturnInspectionRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class InspectionService {

    private final PickupReturnInspectionRepository inspectionRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BookingService bookingService;

    public InspectionService(PickupReturnInspectionRepository inspectionRepository,
                             BookingRepository bookingRepository,
                             UserRepository userRepository,
                             UserRoleRepository userRoleRepository,
                             BookingService bookingService) {
        this.inspectionRepository = inspectionRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.bookingService = bookingService;
    }

    @Transactional
    public PickupReturnInspection recordInspection(UUID bookingId,
                                                   String actorEmail,
                                                   PickupReturnInspection.InspectionType type,
                                                   Integer odometerKm,
                                                   String fuelLevel,
                                                   String notes) {
        User actor = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        boolean isOwner = booking.getVehicle().getOwner().getId().equals(actor.getId());
        boolean isAdmin = userRoleRepository.findRolesByUserId(actor.getId()).contains(Role.ADMIN);
        if (!isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the vehicle owner or admin can record inspections");
        }

        if (type == PickupReturnInspection.InspectionType.PICKUP) {
            bookingService.transitionStatus(booking, "ACTIVE");
        } else {
            bookingService.transitionStatus(booking, "COMPLETED");
        }
        bookingRepository.save(booking);

        PickupReturnInspection inspection = new PickupReturnInspection();
        inspection.setBooking(booking);
        inspection.setInspectionType(type);
        inspection.setOdometerKm(odometerKm);
        inspection.setFuelLevel(fuelLevel);
        inspection.setNotes(notes);
        inspection.setPhotoStorageKeys("[]");
        inspection.setCompletedBy(actor.getId());
        return inspectionRepository.save(inspection);
    }

    @Transactional(readOnly = true)
    public List<PickupReturnInspection> getInspectionsForBooking(UUID bookingId, String actorEmail) {
        User actor = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        boolean isCustomer = booking.getCustomer().getId().equals(actor.getId());
        boolean isOwner = booking.getVehicle().getOwner().getId().equals(actor.getId());
        boolean isAdmin = userRoleRepository.findRolesByUserId(actor.getId()).contains(Role.ADMIN);
        if (!isCustomer && !isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized");
        }
        return inspectionRepository.findByBookingId(bookingId);
    }
}
