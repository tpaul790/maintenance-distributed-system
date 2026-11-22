package com.maintenance.tenant.service;

import com.maintenance.tenant.entity.Building;
import com.maintenance.tenant.exception.NoBuildingForAdminException;
import com.maintenance.tenant.repository.BuildingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BuildingService {

    private final BuildingRepository buildingRepository;

    public BuildingService(BuildingRepository buildingRepository) {
        this.buildingRepository = buildingRepository;
    }

    @Transactional(readOnly = true)
    public Building getBuildingByAdminId(UUID adminId) {
        return buildingRepository.findByAdminId(adminId)
                .orElseThrow(NoBuildingForAdminException::new);
    }
}
