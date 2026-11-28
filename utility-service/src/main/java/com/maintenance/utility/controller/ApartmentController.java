package com.maintenance.utility.controller;

import com.maintenance.utility.dto.ApartmentDto;
import com.maintenance.utility.security.AuthenticatedUser;
import com.maintenance.utility.service.AccessGuard;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/utilities/apartments")
public class ApartmentController {

    private final AccessGuard guard;

    public ApartmentController(AccessGuard guard) {
        this.guard = guard;
    }

    @GetMapping
    public List<ApartmentDto> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return guard.listApartments(user);
    }
}
