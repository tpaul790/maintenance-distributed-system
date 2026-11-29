package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.EntranceResponse;
import com.maintenance.tenant.entity.Building;
import com.maintenance.tenant.exception.NoBuildingForAdminException;
import com.maintenance.tenant.repository.BuildingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class BuildingService {

    private final BuildingRepository buildingRepository;
    private final EntranceService entranceService;

    public BuildingService(BuildingRepository buildingRepository, EntranceService entranceService) {
        this.buildingRepository = buildingRepository;
        this.entranceService = entranceService;
    }

    @Transactional(readOnly = true)
    public Building getBuildingByAdminId(UUID adminId) {
        return buildingRepository.findByAdminId(adminId)
                .orElseThrow(NoBuildingForAdminException::new);
    }

    @Transactional(readOnly = true)
    public List<EntranceResponse> getEntrances(UUID adminId) {
        Building building = getBuildingByAdminId(adminId);
        return entranceService.listBuildingEntrances(building.getId()).stream()
                .map(EntranceResponse::from)
                .toList();
    }
}
