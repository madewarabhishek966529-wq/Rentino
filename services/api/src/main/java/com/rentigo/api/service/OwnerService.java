package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.entity.OwnerProfile;
import com.rentigo.api.entity.OwnerProfile.VerificationStatus;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.OwnerProfileRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OwnerService {

    private final OwnerProfileRepository ownerProfileRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final AuditService auditService;

    public OwnerService(OwnerProfileRepository ownerProfileRepository,
                        UserRepository userRepository,
                        UserRoleRepository userRoleRepository,
                        AuditService auditService) {
        this.ownerProfileRepository = ownerProfileRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.auditService = auditService;
    }

    @Transactional
    public OwnerProfile createOwnerProfile(String userEmail, String payoutProviderRef) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));

        if (ownerProfileRepository.existsByUserId(user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "OWNER_PROFILE_EXISTS", "Owner profile already exists");
        }

        OwnerProfile profile = new OwnerProfile();
        profile.setUser(user);
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setPayoutProviderRef(payoutProviderRef);
        profile = ownerProfileRepository.save(profile);

        if (!userRoleRepository.findRolesByUserId(user.getId()).contains(Role.OWNER)) {
            UserRole ownerRole = new UserRole();
            ownerRole.setId(new UserRole.UserRoleId(user.getId(), Role.OWNER));
            ownerRole.setUser(user);
            ownerRole.setRole(Role.OWNER);
            userRoleRepository.save(ownerRole);
        }

        auditService.logAction(user.getId(), "OWNER_PROFILE_CREATED", "OWNER_PROFILE", profile.getId(), "{}");
        return profile;
    }

    @Transactional(readOnly = true)
    public OwnerProfile getOwnerProfileByEmail(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        return ownerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OWNER_PROFILE_NOT_FOUND", "Owner profile not found"));
    }

    @Transactional
    public OwnerProfile updateVerificationStatus(UUID profileId, VerificationStatus status, UUID adminUserId) {
        OwnerProfile profile = ownerProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OWNER_PROFILE_NOT_FOUND", "Owner profile not found"));
        profile.setVerificationStatus(status);
        profile = ownerProfileRepository.save(profile);
        auditService.logAction(adminUserId, "OWNER_" + status.name(), "OWNER_PROFILE", profileId, "{}");
        return profile;
    }
}
