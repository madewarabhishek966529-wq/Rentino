package com.rentigo.api.repository;

import com.rentigo.api.entity.TokenBlocklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TokenBlocklistRepository extends JpaRepository<TokenBlocklist, UUID> {

    Optional<TokenBlocklist> findByJti(String jti);

    void deleteByExpiresAtBefore(java.time.Instant expiry);
}