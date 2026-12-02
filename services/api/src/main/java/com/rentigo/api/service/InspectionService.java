package com.rentigo.api.service;

import com.rentigo.api.entity.PickupReturnInspection;
import com.rentigo.api.repository.PickupReturnInspectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InspectionService {

    private final PickupReturnInspectionRepository inspectionRepository;

    public InspectionService(PickupReturnInspectionRepository inspectionRepository) {
        this.inspectionRepository = inspectionRepository;
    }

    @Transactional
    public PickupReturnInspection recordInspection(UUID bookingId, PickupReturnInspection.InspectionType type,
                                                    Integer odometerKm, String fuelLevel, String notes) {
        PickupReturnInspection inspection = new PickupReturnInspection();
        inspection.setBooking(null); // Set via service layer with booking lookup
        inspection.setInspectionType(type);
        inspection.setOdometerKm(odometerKm);
        inspection.setFuelLevel(fuelLevel);
        inspection.setNotes(notes);
        return inspectionRepository.save(inspection);
    }
}