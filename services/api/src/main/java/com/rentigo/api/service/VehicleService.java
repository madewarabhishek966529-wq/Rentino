package com.rentigo.api.service;

import com.rentigo.api.dto.CreateVehicleRequest;
import com.rentigo.api.dto.UpdateVehicleRequest;
import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import com.rentigo.api.repository.OwnerProfileRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final OwnerProfileRepository ownerProfileRepository;

    public VehicleService(VehicleRepository vehicleRepository,
                          UserRepository userRepository,
                          OwnerProfileRepository ownerProfileRepository) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.ownerProfileRepository = ownerProfileRepository;
    }

    @Transactional
    public VehicleDto createVehicle(UUID ownerUserId, CreateVehicleRequest request) {
        User owner = userRepository.findById(ownerUserId)
                .orElseThrow(() -> new RuntimeException("Owner not found"));
        ownerProfileRepository.findByUserId(ownerUserId)
                .orElseThrow(() -> new RuntimeException("Owner profile not found"));
        Vehicle vehicle = new Vehicle();
        vehicle.setOwner(owner);

    @Transactional(readOnly = true)
    public VehicleDto getVehicleById(UUID vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));
        return toDto(vehicle);
    }

    @Transactional(readOnly = true)
    public Page<VehicleDto> searchVehicles(String city, String vehicleType, Integer seats,
                                           String transmission, String fuelType,
                                           Long minPrice, Long maxPrice, Pageable pageable) {
        return vehicleRepository.search(
                ListingStatus.ACTIVE, city, vehicleType, seats, transmission, fuelType,
                minPrice, maxPrice, pageable
        ).map(this::toDto);
    }

    @Transactional
    public VehicleDto updateVehicle(UUID vehicleId, UUID ownerUserId, UpdateVehicleRequest request) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(ownerUserId)) {
            throw new RuntimeException("Not authorized to update this vehicle");
        }
        if (request.getMake() != null) vehicle.setMake(request.getMake());
        if (request.getModel() != null) vehicle.setModel(request.getModel());
        if (request.getVariant() != null) vehicle.setVariant(request.getVariant());
        if (request.getVehicleType() != null) vehicle.setVehicleType(request.getVehicleType());
        if (request.getTransmission() != null) vehicle.setTransmission(request.getTransmission());
        if (request.getFuelType() != null) vehicle.setFuelType(request.getFuelType());
        if (request.getSeats() != null) vehicle.setSeats(request.getSeats());
        if (request.getCity() != null) vehicle.setCity(request.getCity());
        if (request.getPickupAddress() != null) vehicle.setPickupAddress(request.getPickupAddress());
        if (request.getLatitude() != null) vehicle.setLatitude(request.getLatitude());
        if (request.getLongitude() != null) vehicle.setLongitude(request.getLongitude());
        if (request.getPricePerDayPaise() != null) vehicle.setPricePerDayPaise(request.getPricePerDayPaise());
        if (request.getSecurityDepositPaise() != null) vehicle.setSecurityDepositPaise(request.getSecurityDepositPaise());
        vehicle = vehicleRepository.save(vehicle);
        return toDto(vehicle);
    }

    @Transactional
    public void deleteVehicle(UUID vehicleId, UUID ownerUserId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(ownerUserId)) {
            throw new RuntimeException("Not authorized to delete this vehicle");
        }
        vehicleRepository.delete(vehicle);
    }

    @Transactional(readOnly = true)
    public List<VehicleDto> getOwnerVehicles(UUID ownerUserId) {
        return vehicleRepository.findByOwnerId(ownerUserId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private VehicleDto toDto(Vehicle vehicle) {
        return new VehicleDto(
            vehicle.getId(), vehicle.getOwner().getId(), vehicle.getMake(),
            vehicle.getModel(), vehicle.getVariant(), vehicle.getVehicleType(),
            vehicle.getTransmission(), vehicle.getFuelType(), vehicle.getSeats(),
            vehicle.getCity(), vehicle.getPickupAddress(), vehicle.getLatitude(),
            vehicle.getLongitude(), vehicle.getPricePerDayPaise(),
            vehicle.getSecurityDepositPaise(), vehicle.getListingStatus().name(),
            java.util.Collections.emptyList()
        );
    }
}
        vehicle.setMake(request.getMake());
        vehicle.setModel(request.getModel());
        vehicle.setVariant(request.getVariant());
        vehicle.setVehicleType(request.getVehicleType());
        vehicle.setTransmission(request.getTransmission());
        vehicle.setFuelType(request.getFuelType());
        vehicle.setSeats(request.getSeats());
        vehicle.setCity(request.getCity());
        vehicle.setPickupAddress(request.getPickupAddress());
        vehicle.setLatitude(request.getLatitude());
        vehicle.setLongitude(request.getLongitude());
        vehicle.setPricePerDayPaise(request.getPricePerDayPaise());
        vehicle.setSecurityDepositPaise(request.getSecurityDepositPaise());
        vehicle.setListingStatus(ListingStatus.PENDING_REVIEW);
        vehicle = vehicleRepository.save(vehicle);
        return toDto(vehicle);
    }
}