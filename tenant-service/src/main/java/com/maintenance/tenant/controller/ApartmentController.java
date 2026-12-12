package com.maintenance.tenant.controller;

import com.maintenance.tenant.dto.ApartmentOverviewResponse;
import com.maintenance.tenant.dto.ApartmentResponse;
import com.maintenance.tenant.dto.AssignTenantRequest;
import com.maintenance.tenant.dto.AssignmentStatus;
import com.maintenance.tenant.dto.CreateApartmentRequest;
import com.maintenance.tenant.dto.UpdateApartmentRequest;
import com.maintenance.tenant.service.ApartmentService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants/apartments")
public class ApartmentController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping
    public List<ApartmentResponse> listByEntrance(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                                  @RequestParam UUID entranceId,
                                                  @RequestParam(defaultValue = "ANY") AssignmentStatus assignmentStatus) {
        return apartmentService.listByEntrance(adminId, entranceId, assignmentStatus).stream()
                .map(ApartmentResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ApartmentOverviewResponse overview(@RequestHeader(USER_ID_HEADER) UUID adminId, @PathVariable UUID id) {
        return apartmentService.overview(adminId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApartmentResponse create(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                    @Valid @RequestBody CreateApartmentRequest request) {
        return ApartmentResponse.from(apartmentService.create(adminId, request));
    }

    @PutMapping("/{id}")
    public ApartmentResponse update(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                    @PathVariable UUID id,
                                    @Valid @RequestBody UpdateApartmentRequest request) {
        return ApartmentResponse.from(apartmentService.update(adminId, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_ID_HEADER) UUID adminId, @PathVariable UUID id) {
        apartmentService.delete(adminId, id);
    }

    @PutMapping("/{id}/tenant")
    public ApartmentResponse assignTenant(@RequestHeader(USER_ID_HEADER) UUID adminId,
                                          @PathVariable UUID id,
                                          @Valid @RequestBody AssignTenantRequest request) {
        return ApartmentResponse.from(apartmentService.assignTenant(adminId, id, request.email()));
    }

    @DeleteMapping("/{id}/tenant")
    public ApartmentResponse evictTenant(@RequestHeader(USER_ID_HEADER) UUID adminId, @PathVariable UUID id) {
        return ApartmentResponse.from(apartmentService.evictTenant(adminId, id));
    }
}
