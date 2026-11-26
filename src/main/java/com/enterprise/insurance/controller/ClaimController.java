package com.enterprise.insurance.controller;

import com.enterprise.insurance.dto.AdjudicationRequest;
import com.enterprise.insurance.dto.ClaimRequest;
import com.enterprise.insurance.dto.ClaimResponse;
import com.enterprise.insurance.service.ClaimService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADJUSTER','ADMIN')")
    public ResponseEntity<ClaimResponse> submit(@Valid @RequestBody ClaimRequest request) {
        ClaimResponse response = claimService.submit(request);
        return ResponseEntity.created(URI.create("/api/v1/claims/" + response.claimNumber())).body(response);
    }

    @PatchMapping("/{claimNumber}/adjudicate")
    @PreAuthorize("hasRole('ADMIN')")
    public ClaimResponse adjudicate(@PathVariable String claimNumber,
            @Valid @RequestBody AdjudicationRequest request) {
        return claimService.adjudicate(claimNumber, request.decision());
    }
}
