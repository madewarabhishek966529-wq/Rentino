package com.rentigo.api.service;

import com.rentigo.api.entity.User;
import com.rentigo.api.entity.OwnerProfile;
import com.rentigo.api.entity.OwnerProfile.VerificationStatus;
import com.rentigo.api.repository.OwnerProfileRepository;
import com.rentigo.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OwnerService {

    private final OwnerProfileRepository ownerProfileRepository;
    private final UserRepository userRepository;

    public OwnerService(OwnerProfileRepository ownerProfileRepository, UserRepository userRepository) {
        this.ownerProfileRepository = ownerProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OwnerProfile createOwnerProfile(UUID userId, String payoutProviderRef) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (ownerProfileRepository.existsByUserId(userId)) {
            throw new RuntimeException("Owner profile already exists");
        }

        OwnerProfile profile = new OwnerProfile();
        profile.setUser(user);
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setPayoutProviderRef(payoutProviderRef);
        return ownerProfileRepository.save(profile);
    }

    @Transactional(readOnly = true)
    public OwnerProfile getOwnerProfile(UUID userId) {
        return ownerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Owner profile not found"));
    }
}