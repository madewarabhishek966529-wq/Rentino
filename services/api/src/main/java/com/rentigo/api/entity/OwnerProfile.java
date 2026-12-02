package com.rentigo.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "owner_profiles")
@Getter
@Setter
public class OwnerProfile {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "payout_provider_ref")
    private String payoutProviderRef;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public enum VerificationStatus {
        PENDING, APPROVED, REJECTED
    }
}