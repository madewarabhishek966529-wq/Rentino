package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.CreateVehicleRequest;
import com.rentigo.api.dto.UpdateVehicleRequest;
import com.rentigo.api.dto.VehicleDto;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.Vehicle;
import com.rentigo.api.entity.Vehicle.ListingStatus;
import com.rentigo.api.entity.VehicleBlackout;
import com.rentigo.api.entity.VehicleDocument;
import com.rentigo.api.entity.VehicleImage;
import com.rentigo.api.repository.OwnerProfileRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.VehicleBlackoutRepository;
import com.rentigo.api.repository.VehicleDocumentRepository;
import com.rentigo.api.repository.VehicleImageRepository;
import com.rentigo.api.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * HTML tag stripper to prevent stored XSS in vehicle listing fields
 * that are rendered in the frontend without escaping.
 */
final class HtmlSanitizer {
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]*>");
    private static final Pattern SCRIPT_PATTERN = Pattern.compile("<script[^>]*>.*?</script>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    static String strip(String value) {
        if (value == null) return null;
        String cleaned = SCRIPT_PATTERN.matcher(value).replaceAll("");
        cleaned = TAG_PATTERN.matcher(cleaned).replaceAll("");
        return cleaned.trim();
    }
}

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final VehicleImageRepository imageRepository;
    private final VehicleDocumentRepository documentRepository;
    private final VehicleBlackoutRepository blackoutRepository;
    private final AuditService auditService;

    public VehicleService(VehicleRepository vehicleRepository,
                          UserRepository userRepository,
                          OwnerProfileRepository ownerProfileRepository,
                          VehicleImageRepository imageRepository,
                          VehicleDocumentRepository documentRepository,
                          VehicleBlackoutRepository blackoutRepository,
                          AuditService auditService) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.imageRepository = imageRepository;
        this.documentRepository = documentRepository;
        this.blackoutRepository = blackoutRepository;
        this.auditService = auditService;
    }

    @Transactional
    public VehicleDto createVehicle(String ownerEmail, CreateVehicleRequest request) {
        User owner = getUserByEmail(ownerEmail);
        ownerProfileRepository.findByUserId(owner.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OWNER_PROFILE_REQUIRED", "Complete owner onboarding first"));

        Vehicle vehicle = new Vehicle();
        vehicle.setOwner(owner);
        vehicle.setMake(HtmlSanitizer.strip(request.getMake()));
        vehicle.setModel(HtmlSanitizer.strip(request.getModel()));
        vehicle.setVariant(HtmlSanitizer.strip(request.getVariant()));
        vehicle.setVehicleType(HtmlSanitizer.strip(request.getVehicleType()));
        vehicle.setTransmission(HtmlSanitizer.strip(request.getTransmission()));
        vehicle.setFuelType(HtmlSanitizer.strip(request.getFuelType()));
        vehicle.setSeats(request.getSeats());
        vehicle.setCity(HtmlSanitizer.strip(request.getCity()));
        vehicle.setPickupAddress(HtmlSanitizer.strip(request.getPickupAddress()));
        vehicle.setLatitude(request.getLatitude() != null ? BigDecimal.valueOf(request.getLatitude()) : null);
        vehicle.setLongitude(request.getLongitude() != null ? BigDecimal.valueOf(request.getLongitude()) : null);
        vehicle.setPricePerDayPaise(request.getPricePerDayPaise());
        vehicle.setSecurityDepositPaise(request.getSecurityDepositPaise() != null ? request.getSecurityDepositPaise() : 0L);
        vehicle.setListingStatus(ListingStatus.PENDING_REVIEW);
        vehicle = vehicleRepository.save(vehicle);

        auditService.logAction(owner.getId(), "VEHICLE_CREATED", "VEHICLE", vehicle.getId(), "{}");
        return toDto(vehicle);
    }

    @Transactional(readOnly = true)
    public VehicleDto getPublicVehicleById(UUID vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (vehicle.getListingStatus() != ListingStatus.ACTIVE) {
            throw new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle is not active");
        }
        return toDto(vehicle);
    }

    @Transactional(readOnly = true)
    public VehicleDto getOwnerVehicleById(UUID vehicleId, String ownerEmail) {
        User owner = getUserByEmail(ownerEmail);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to view this vehicle");
        }
        return toDto(vehicle);
    }

    @Transactional(readOnly = true)
    public Page<VehicleDto> searchVehicles(String city, String vehicleType, Integer seats,
                                           String transmission, String fuelType,
                                           Long minPrice, Long maxPrice,
                                           Instant startAt, Instant endAt,
                                           Pageable pageable) {
        if ((startAt != null && endAt == null) || (startAt == null && endAt != null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Both startAt and endAt are required together");
        }
        if (startAt != null && !endAt.isAfter(startAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "endAt must be after startAt");
        }
        boolean filterDates = startAt != null;
        return vehicleRepository.search(
                ListingStatus.ACTIVE,
                blankToEmpty(city),
                blankToEmpty(vehicleType),
                seats != null ? seats : 0,
                blankToEmpty(transmission),
                blankToEmpty(fuelType),
                minPrice != null ? minPrice : 0L,
                maxPrice != null ? maxPrice : 0L,
                filterDates,
                filterDates ? startAt : Instant.EPOCH,
                filterDates ? endAt : Instant.EPOCH,
                pageable
        ).map(this::toDto);
    }

    @Transactional
    public VehicleDto updateVehicle(UUID vehicleId, String ownerEmail, UpdateVehicleRequest request) {
        User owner = getUserByEmail(ownerEmail);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to update this vehicle");
        }
        if (request.getMake() != null) vehicle.setMake(HtmlSanitizer.strip(request.getMake()));
        if (request.getModel() != null) vehicle.setModel(HtmlSanitizer.strip(request.getModel()));
        if (request.getVariant() != null) vehicle.setVariant(HtmlSanitizer.strip(request.getVariant()));
        if (request.getVehicleType() != null) vehicle.setVehicleType(HtmlSanitizer.strip(request.getVehicleType()));
        if (request.getTransmission() != null) vehicle.setTransmission(HtmlSanitizer.strip(request.getTransmission()));
        if (request.getFuelType() != null) vehicle.setFuelType(HtmlSanitizer.strip(request.getFuelType()));
        if (request.getSeats() != null) vehicle.setSeats(request.getSeats());
        if (request.getCity() != null) vehicle.setCity(HtmlSanitizer.strip(request.getCity()));
        if (request.getPickupAddress() != null) vehicle.setPickupAddress(HtmlSanitizer.strip(request.getPickupAddress()));
        if (request.getLatitude() != null) vehicle.setLatitude(BigDecimal.valueOf(request.getLatitude()));
        if (request.getLongitude() != null) vehicle.setLongitude(BigDecimal.valueOf(request.getLongitude()));
        if (request.getPricePerDayPaise() != null) vehicle.setPricePerDayPaise(request.getPricePerDayPaise());
        if (request.getSecurityDepositPaise() != null) vehicle.setSecurityDepositPaise(request.getSecurityDepositPaise());
        vehicle = vehicleRepository.save(vehicle);
        return toDto(vehicle);
    }

    @Transactional
    public void deleteVehicle(UUID vehicleId, String ownerEmail) {
        User owner = getUserByEmail(ownerEmail);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to delete this vehicle");
        }
        vehicle.setListingStatus(ListingStatus.ARCHIVED);
        vehicleRepository.save(vehicle);
        auditService.logAction(owner.getId(), "VEHICLE_ARCHIVED", "VEHICLE", vehicleId, "{}");
    }

    @Transactional(readOnly = true)
    public List<VehicleDto> getOwnerVehicles(String ownerEmail) {
        User owner = getUserByEmail(ownerEmail);
        return vehicleRepository.findByOwnerId(owner.getId()).stream()
                .filter(v -> v.getListingStatus() != ListingStatus.ARCHIVED)
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public VehicleImage addVehicleImage(UUID vehicleId, String ownerEmail, String storageKey, Integer displayOrder) {
        Vehicle vehicle = getOwnedVehicle(vehicleId, ownerEmail);
        VehicleImage image = new VehicleImage();
        image.setVehicle(vehicle);
        image.setStorageKey(storageKey);
        image.setDisplayOrder(displayOrder != null ? displayOrder : 0);
        return imageRepository.save(image);
    }

    @Transactional
    public VehicleDocument addVehicleDocument(UUID vehicleId, String ownerEmail, String documentType, String privateStorageKey) {
        Vehicle vehicle = getOwnedVehicle(vehicleId, ownerEmail);
        VehicleDocument doc = new VehicleDocument();
        doc.setVehicle(vehicle);
        doc.setDocumentType(documentType);
        doc.setPrivateStorageKey(privateStorageKey);
        return documentRepository.save(doc);
    }

    @Transactional
    public VehicleBlackout addBlackout(UUID vehicleId, String ownerEmail, Instant startsAt, Instant endsAt, String reason) {
        if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BLACKOUT", "endsAt must be after startsAt");
        }
        Vehicle vehicle = getOwnedVehicle(vehicleId, ownerEmail);
        VehicleBlackout blackout = new VehicleBlackout();
        blackout.setVehicle(vehicle);
        blackout.setStartsAt(startsAt);
        blackout.setEndsAt(endsAt);
        blackout.setReason(reason);
        return blackoutRepository.save(blackout);
    }

    @Transactional(readOnly = true)
    public List<VehicleBlackout> getBlackouts(UUID vehicleId, String ownerEmail) {
        getOwnedVehicle(vehicleId, ownerEmail);
        return blackoutRepository.findByVehicleId(vehicleId);
    }

    @Transactional
    public VehicleDto moderateVehicle(UUID vehicleId, ListingStatus targetStatus, String adminEmail) {
        User admin = getUserByEmail(adminEmail);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        vehicle.setListingStatus(targetStatus);
        vehicle = vehicleRepository.save(vehicle);
        auditService.logAction(admin.getId(), "VEHICLE_" + targetStatus.name(), "VEHICLE", vehicleId, "{}");
        return toDto(vehicle);
    }

    @Transactional(readOnly = true)
    public List<VehicleDto> getVehiclesByStatus(ListingStatus status) {
        return vehicleRepository.findByListingStatus(status).stream()
                .map(this::toDto)
                .toList();
    }

    private Vehicle getOwnedVehicle(UUID vehicleId, String ownerEmail) {
        User owner = getUserByEmail(ownerEmail);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized for this vehicle");
        }
        return vehicle;
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    private String blankToEmpty(String value) {
        return (value == null || value.isBlank()) ? "" : value.trim();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private VehicleDto toDto(Vehicle vehicle) {
        List<String> imageUrls = imageRepository.findByVehicleIdOrderByDisplayOrderAsc(vehicle.getId()).stream()
                .map(VehicleImage::getStorageKey)
                .toList();
        return new VehicleDto(
            vehicle.getId(),
            vehicle.getOwner().getId(),
            vehicle.getMake(),
            vehicle.getModel(),
            vehicle.getVariant(),
            vehicle.getVehicleType(),
            vehicle.getTransmission(),
            vehicle.getFuelType(),
            vehicle.getSeats(),
            vehicle.getCity(),
            vehicle.getPickupAddress(),
            vehicle.getLatitude() != null ? vehicle.getLatitude().doubleValue() : null,
            vehicle.getLongitude() != null ? vehicle.getLongitude().doubleValue() : null,
            vehicle.getPricePerDayPaise(),
            vehicle.getSecurityDepositPaise(),
            vehicle.getListingStatus().name(),
            imageUrls
        );
    }
}
