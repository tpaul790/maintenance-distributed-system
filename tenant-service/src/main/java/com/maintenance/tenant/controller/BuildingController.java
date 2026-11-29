package com.maintenance.tenant.controller;

import com.maintenance.tenant.dto.BuildingOverviewResponse;
import com.maintenance.tenant.dto.EntranceRequest;
import com.maintenance.tenant.dto.EntranceResponse;
import com.maintenance.tenant.dto.UpdateBuildingRequest;
import com.maintenance.tenant.service.BuildingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @PutMapping("/overview")
    public BuildingOverviewResponse updateOverview(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                                   @Valid @RequestBody UpdateBuildingRequest request) {
        return BuildingOverviewResponse.from(buildingService.updateAddress(adminId, request.address()));
    }

    @GetMapping("/entrances")
    public List<EntranceResponse> entrances(@RequestHeader(USER_ID_HEADER) UUID adminId) {
        return buildingService.getEntrances(adminId);
    }

    @PostMapping("/entrances")
    @ResponseStatus(HttpStatus.CREATED)
    public EntranceResponse createEntrance(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                           @Valid @RequestBody EntranceRequest request) {
        return EntranceResponse.from(buildingService.createEntrance(adminId, request.name()));
    }

    @PutMapping("/entrances/{id}")
    public EntranceResponse renameEntrance(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                           @PathVariable UUID id,
                                           @Valid @RequestBody EntranceRequest request) {
        return EntranceResponse.from(buildingService.renameEntrance(adminId, id, request.name()));
    }

    @DeleteMapping("/entrances/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEntrance(@RequestHeader(USER_ID_HEADER) UUID adminId, @PathVariable UUID id) {
        buildingService.deleteEntrance(adminId, id);
    }
}
