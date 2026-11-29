package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Building;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BuildingRepository extends JpaRepository<Building, UUID> {
    Optional<Building> findByAdminId(UUID adminId);
}
