package com.rentigo.api.repository;

import com.rentigo.api.entity.FailedLoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface FailedLoginAttemptRepository extends JpaRepository<FailedLoginAttempt, UUID> {

    @Query("""
        SELECT f FROM FailedLoginAttempt f
        WHERE f.email = :email
        AND f.attemptAt > :since
    """)
    List<FailedLoginAttempt> findByEmailAndAttemptAtAfter(
            @Param("email") String email,
            @Param("since") Instant since
    );

    long countByEmailAndAttemptAtAfter(String email, Instant since);

    void deleteByEmail(String email);
}