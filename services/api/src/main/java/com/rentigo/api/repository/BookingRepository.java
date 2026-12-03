package com.rentigo.api.repository;

import com.rentigo.api.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @Query("""
        SELECT b FROM Booking b
        WHERE b.vehicle.id = :vehicleId
        AND b.reservedEndsAt > :startsAt
        AND b.reservedStartsAt < :endsAt
        AND b.status NOT IN ('CANCELLED', 'EXPIRED', 'PAYMENT_FAILED', 'REFUNDED')
        """)
    List<Booking> findConflictingBookings(
        @Param("vehicleId") UUID vehicleId,
        @Param("startsAt") Instant startsAt,
        @Param("endsAt") Instant endsAt
    );

    Optional<Booking> findByCustomerIdAndIdempotencyKey(UUID customerId, String idempotencyKey);

    Page<Booking> findByCustomerIdOrderByCreatedAtDesc(UUID customerId, Pageable pageable);

    Page<Booking> findByVehicleOwnerIdOrderByCreatedAtDesc(UUID ownerId, Pageable pageable);

    long countByStatus(String status);
}
