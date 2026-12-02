package com.rentigo.api.repository;

import com.rentigo.api.entity.BookingPriceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BookingPriceItemRepository extends JpaRepository<BookingPriceItem, UUID> {
    List<BookingPriceItem> findByBookingId(UUID bookingId);
}