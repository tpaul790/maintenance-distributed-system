package com.maintenance.tenant.controller;

import com.maintenance.tenant.dto.ApartmentResponse;
import com.maintenance.tenant.dto.ScaraRequest;
import com.maintenance.tenant.dto.ScaraResponse;
import com.maintenance.tenant.service.ApartmentService;
import com.maintenance.tenant.service.ScaraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants/scari")
public class ScaraController {

    private final ScaraService scaraService;
    private final ApartmentService apartmentService;

    public ScaraController(ScaraService scaraService, ApartmentService apartmentService) {
        this.scaraService = scaraService;
        this.apartmentService = apartmentService;
    }

    @GetMapping
    public List<ScaraResponse> findAll() {
        return scaraService.findAll();
    }

    @GetMapping("/{id}")
    public ScaraResponse findById(@PathVariable UUID id) {
        return scaraService.findById(id);
    }

    @GetMapping("/{id}/apartments")
    public List<ApartmentResponse> findApartments(@PathVariable UUID id) {
        return apartmentService.findByScaraId(id);
    }

    @PostMapping
    public ResponseEntity<ScaraResponse> create(@Valid @RequestBody ScaraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scaraService.create(request));
    }

    @PutMapping("/{id}")
    public ScaraResponse update(@PathVariable UUID id, @Valid @RequestBody ScaraRequest request) {
        return scaraService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        scaraService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
