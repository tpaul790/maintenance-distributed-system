package com.maintenance.tenant.controller;

import com.maintenance.tenant.dto.ApartmentRequest;
import com.maintenance.tenant.dto.ApartmentResponse;
import com.maintenance.tenant.dto.AssignTenantRequest;
import com.maintenance.tenant.service.ApartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants/apartments")
public class ApartmentController {

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping
    public List<ApartmentResponse> findAll(
            @RequestParam(required = false) UUID scaraId,
            @RequestParam(required = false) UUID userId
    ) {
        return apartmentService.findAll(scaraId, userId);
    }

    @GetMapping("/{id}")
    public ApartmentResponse findById(@PathVariable UUID id) {
        return apartmentService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ApartmentResponse> create(@Valid @RequestBody ApartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apartmentService.create(request));
    }

    @PutMapping("/{id}")
    public ApartmentResponse update(@PathVariable UUID id, @Valid @RequestBody ApartmentRequest request) {
        return apartmentService.update(id, request);
    }

    @PatchMapping("/{id}/tenant")
    public ApartmentResponse assignTenant(@PathVariable UUID id, @RequestBody AssignTenantRequest request) {
        return apartmentService.assignTenant(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        apartmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
