package com.rentigo.api.repository;

import com.rentigo.api.entity.VehicleImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VehicleImageRepository extends JpaRepository<VehicleImage, UUID> {
    List<VehicleImage> findByVehicleIdOrderByDisplayOrderAsc(UUID vehicleId);
    void deleteByVehicleId(UUID vehicleId);
}