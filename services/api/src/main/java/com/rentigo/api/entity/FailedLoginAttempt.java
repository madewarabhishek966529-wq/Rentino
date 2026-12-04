package com.rentigo.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "failed_login_attempts")
@Getter
@Setter
public class FailedLoginAttempt {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private Instant attemptAt = Instant.now();

    @Column(name = "ip_address", length = 45)
    private String ipAddress;
}