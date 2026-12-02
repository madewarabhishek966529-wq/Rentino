package com.rentigo.api.repository;

import com.rentigo.api.entity.PickupReturnInspection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PickupReturnInspectionRepository extends JpaRepository<PickupReturnInspection, UUID> {
    List<PickupReturnInspection> findByBookingId(UUID bookingId);
}