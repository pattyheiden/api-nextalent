package com.nextalent.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

public final class CompatibilityDtos {
    private CompatibilityDtos() {
    }

    public record CompatibilityRequirementInput(String skillId, String category, int minLevel) {
    }

    public record CompatibilityInput(String participantId, String vacancyId,
                                     List<CompatibilityRequirementInput> requirements) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CompatibilityRequirementResult(String skillId, String category, Integer minLevel, Integer actualLevel,
                                                 String status, String reason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CompatibilityResult(String participantId, String vacancyId, BigDecimal technicalScore,
                                      BigDecimal behavioralScore, BigDecimal overallScore,
                                      List<CompatibilityRequirementResult> requirements) {
    }
}
