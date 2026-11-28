package com.maintenance.utility.controller;

import com.maintenance.utility.dto.IndexLogRequest;
import com.maintenance.utility.dto.IndexLogResponse;
import com.maintenance.utility.security.AuthenticatedUser;
import com.maintenance.utility.service.IndexLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/utilities/index-logs")
public class IndexLogController {

    private final IndexLogService indexLogService;

    public IndexLogController(IndexLogService indexLogService) {
        this.indexLogService = indexLogService;
    }

    @GetMapping
    public List<IndexLogResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) UUID apartmentId,
            @RequestParam(required = false) String month
    ) {
        return indexLogService.findAll(user, apartmentId, month);
    }

    @PostMapping
    public ResponseEntity<IndexLogResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody IndexLogRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indexLogService.create(user, request));
    }

    @PutMapping("/{id}")
    public IndexLogResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody IndexLogRequest request
    ) {
        return indexLogService.update(user, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        indexLogService.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
