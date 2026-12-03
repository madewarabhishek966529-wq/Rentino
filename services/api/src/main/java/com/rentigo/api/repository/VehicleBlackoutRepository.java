package com.rentigo.api.repository;

import com.rentigo.api.entity.VehicleBlackout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface VehicleBlackoutRepository extends JpaRepository<VehicleBlackout, UUID> {
    List<VehicleBlackout> findByVehicleId(UUID vehicleId);

    @Query("""
        SELECT b FROM VehicleBlackout b
        WHERE b.vehicle.id = :vehicleId
        AND b.endsAt > :startsAt
        AND b.startsAt < :endsAt
        """)
    List<VehicleBlackout> findOverlapping(
        @Param("vehicleId") UUID vehicleId,
        @Param("startsAt") Instant startsAt,
        @Param("endsAt") Instant endsAt
    );
}
