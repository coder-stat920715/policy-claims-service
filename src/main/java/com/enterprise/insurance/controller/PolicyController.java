package com.enterprise.insurance.controller;

import com.enterprise.insurance.dto.PolicyRequest;
import com.enterprise.insurance.dto.PolicyResponse;
import com.enterprise.insurance.service.PolicyService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/policies")
public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('UNDERWRITER','ADMIN')")
    public ResponseEntity<PolicyResponse> issue(@Valid @RequestBody PolicyRequest request) {
        PolicyResponse response = policyService.issue(request);
        return ResponseEntity.created(URI.create("/api/v1/policies/" + response.policyNumber())).body(response);
    }

    @GetMapping("/{policyNumber}")
    @PreAuthorize("hasAnyRole('ADJUSTER','UNDERWRITER','ADMIN')")
    public PolicyResponse get(@PathVariable String policyNumber) {
        return policyService.get(policyNumber);
    }
}
