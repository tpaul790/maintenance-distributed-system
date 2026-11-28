package com.maintenance.utility.controller;

import com.maintenance.utility.dto.BillResponse;
import com.maintenance.utility.dto.CalculateBillsRequest;
import com.maintenance.utility.dto.CalculateBillsResponse;
import com.maintenance.utility.dto.PublishBillsRequest;
import com.maintenance.utility.dto.PublishBillsResponse;
import com.maintenance.utility.security.AuthenticatedUser;
import com.maintenance.utility.service.BillService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/utilities/bills")
public class BillController {

    private final BillService billService;

    public BillController(BillService billService) {
        this.billService = billService;
    }

    @GetMapping
    public List<BillResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) UUID apartmentId,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) Boolean statusTrimisa
    ) {
        return billService.findAll(user, apartmentId, month, statusTrimisa);
    }

    @GetMapping("/{id}")
    public BillResponse findById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return billService.findById(user, id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        BillService.DownloadableBill doc = billService.renderBillDocument(user, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(doc.filename(), StandardCharsets.UTF_8).build().toString())
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body(doc.content().getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/calculate")
    public CalculateBillsResponse calculate(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CalculateBillsRequest request
    ) {
        return billService.calculate(user, request);
    }

    @PostMapping("/publish")
    public PublishBillsResponse publishMonth(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PublishBillsRequest request
    ) {
        return billService.publishMonth(user, request);
    }

    @PatchMapping("/{id}/publish")
    public BillResponse publishOne(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        return billService.publishOne(user, id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id
    ) {
        billService.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
