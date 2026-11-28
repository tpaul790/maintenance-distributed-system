package com.maintenance.utility.controller;

import com.maintenance.utility.dto.UtilityApartmentResponse;
import com.maintenance.utility.security.AuthenticatedUser;
import com.maintenance.utility.service.UtilityApartmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/utilities/apartments")
public class UtilityApartmentController {

    private final UtilityApartmentService apartmentService;

    public UtilityApartmentController(UtilityApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping
    public List<UtilityApartmentResponse> findVisible(@AuthenticationPrincipal AuthenticatedUser user) {
        return apartmentService.findVisibleApartments(user);
    }
}
