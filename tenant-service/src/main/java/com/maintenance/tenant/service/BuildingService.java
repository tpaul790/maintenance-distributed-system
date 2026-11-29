package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.EntranceResponse;
import com.maintenance.tenant.entity.Building;
import com.maintenance.tenant.entity.Entrance;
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

    @Transactional
    public Building updateAddress(UUID adminId, String address) {
        Building building = getBuildingByAdminId(adminId);
        building.setAddress(address.trim());
        return building;
    }

    @Transactional(readOnly = true)
    public List<EntranceResponse> getEntrances(UUID adminId) {
        Building building = getBuildingByAdminId(adminId);
        return entranceService.listBuildingEntrances(building.getId()).stream()
                .map(EntranceResponse::from)
                .toList();
    }

    @Transactional
    public Entrance createEntrance(UUID adminId, String name) {
        return entranceService.create(getBuildingByAdminId(adminId).getId(), name);
    }

    @Transactional
    public Entrance renameEntrance(UUID adminId, UUID entranceId, String name) {
        return entranceService.rename(entranceId, getBuildingByAdminId(adminId).getId(), name);
    }

    @Transactional
    public void deleteEntrance(UUID adminId, UUID entranceId) {
        entranceService.delete(entranceId, getBuildingByAdminId(adminId).getId());
    }
}
