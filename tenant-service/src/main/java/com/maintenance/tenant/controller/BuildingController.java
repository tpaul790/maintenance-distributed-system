package com.maintenance.tenant.controller;

import com.maintenance.tenant.dto.BuildingOverviewResponse;
import com.maintenance.tenant.dto.EntranceResponse;
import com.maintenance.tenant.service.BuildingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants/buildings")
public class BuildingController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final BuildingService buildingService;

    public BuildingController(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    @GetMapping("/overview")
    public BuildingOverviewResponse overview(@RequestHeader(USER_ID_HEADER) UUID adminId) {
        return BuildingOverviewResponse.from(buildingService.getBuildingByAdminId(adminId));
    }

    @GetMapping("/entrances")
    public List<EntranceResponse> entrances(@RequestHeader(USER_ID_HEADER) UUID adminId) {
        return buildingService.getEntrances(adminId);
    }
}
