package com.rentigo.api.repository;

import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByOwnerId(UUID ownerId);

    List<Vehicle> findByListingStatus(ListingStatus status);

    List<Vehicle> findByCityAndListingStatus(String city, ListingStatus status);

    @Query("""
        SELECT v FROM Vehicle v
        WHERE v.listingStatus = :status
        AND (:city IS NULL OR v.city = :city)
        AND (:vehicleType IS NULL OR v.vehicleType = :vehicleType)
        AND (:seats IS NULL OR v.seats >= :seats)
        AND (:transmission IS NULL OR v.transmission = :transmission)
        AND (:fuelType IS NULL OR v.fuelType = :fuelType)
        AND (:minPrice IS NULL OR v.pricePerDayPaise >= :minPrice)
        AND (:maxPrice IS NULL OR v.pricePerDayPaise <= :maxPrice)
        """)
    List<Vehicle> search(
        @Param("status") ListingStatus status,
        @Param("city") String city,
        @Param("vehicleType") String vehicleType,
        @Param("seats") Integer seats,
        @Param("transmission") String transmission,
        @Param("fuelType") String fuelType,
        @Param("minPrice") Long minPrice,
        @Param("maxPrice") Long maxPrice
    );

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}