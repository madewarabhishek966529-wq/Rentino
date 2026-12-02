package com.rentigo.api.repository;

import com.rentigo.api.entity.UserRole;
import com.rentigo.api.entity.UserRole.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UserRole.UserRoleId> {
    List<UserRole> findByUserId(UUID userId);
    Set<Role> findRolesByUserId(UUID userId);
}