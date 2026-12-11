package com.maintenance.auth.controller;

import com.maintenance.auth.dto.TenantAccountRequest;
import com.maintenance.auth.dto.TenantAccountResponse;
import com.maintenance.auth.entity.User;
import com.maintenance.auth.service.TenantAccountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final TenantAccountService tenantAccountService;

    public InternalUserController(TenantAccountService tenantAccountService) {
        this.tenantAccountService = tenantAccountService;
    }

    @PostMapping("/tenants")
    public TenantAccountResponse findOrCreateTenant(@Valid @RequestBody TenantAccountRequest request) {
        User user = tenantAccountService.findOrCreateTenant(request.email());
        return new TenantAccountResponse(user.getId(), user.getEmail());
    }
}
