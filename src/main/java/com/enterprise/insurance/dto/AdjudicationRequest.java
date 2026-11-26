package com.enterprise.insurance.dto;

import com.enterprise.insurance.domain.Decision;
import jakarta.validation.constraints.NotNull;

public record AdjudicationRequest(@NotNull Decision decision) {
}
