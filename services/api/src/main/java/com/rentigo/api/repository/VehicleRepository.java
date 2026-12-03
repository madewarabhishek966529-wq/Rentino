package com.rentigo.api.repository;

import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByOwnerId(UUID ownerId);

    List<Vehicle> findByListingStatus(ListingStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vehicle v WHERE v.id = :id")
    Optional<Vehicle> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        SELECT v FROM Vehicle v
        WHERE v.listingStatus = :status
        AND (:city IS NULL OR LOWER(v.city) = LOWER(:city))
        AND (:vehicleType IS NULL OR LOWER(v.vehicleType) = LOWER(:vehicleType))
        AND (:seats IS NULL OR v.seats >= :seats)
        AND (:transmission IS NULL OR LOWER(v.transmission) = LOWER(:transmission))
        AND (:fuelType IS NULL OR LOWER(v.fuelType) = LOWER(:fuelType))
        AND (:minPrice IS NULL OR v.pricePerDayPaise >= :minPrice)
        AND (:maxPrice IS NULL OR v.pricePerDayPaise <= :maxPrice)
        AND (:startAt IS NULL OR :endAt IS NULL OR (
            NOT EXISTS (
                SELECT b.id FROM Booking b
                WHERE b.vehicle.id = v.id
                AND b.reservedEndsAt > :startAt
                AND b.reservedStartsAt < :endAt
                AND b.status NOT IN ('CANCELLED', 'EXPIRED', 'PAYMENT_FAILED', 'REFUNDED')
            )
            AND NOT EXISTS (
                SELECT vb.id FROM VehicleBlackout vb
                WHERE vb.vehicle.id = v.id
                AND vb.endsAt > :startAt
                AND vb.startsAt < :endAt
            )
        ))
        """)
    Page<Vehicle> search(
        @Param("status") ListingStatus status,
        @Param("city") String city,
        @Param("vehicleType") String vehicleType,
        @Param("seats") Integer seats,
        @Param("transmission") String transmission,
        @Param("fuelType") String fuelType,
        @Param("minPrice") Long minPrice,
        @Param("maxPrice") Long maxPrice,
        @Param("startAt") Instant startAt,
        @Param("endAt") Instant endAt,
        Pageable pageable
    );

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}
