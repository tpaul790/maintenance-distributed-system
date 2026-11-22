package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Building;

import java.util.UUID;

public record BuildingOverviewResponse(UUID id, String address) {

    public static BuildingOverviewResponse from(Building building) {
        return new BuildingOverviewResponse(building.getId(), building.getAddress());
    }
}
