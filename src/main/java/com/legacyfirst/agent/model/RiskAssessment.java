package com.legacyfirst.agent.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RiskAssessment {

    @JsonProperty("risk_level")
    private RiskLevel riskLevel;

    @JsonProperty("risk_reasons")
    private List<String> riskReasons;

    public enum RiskLevel {
        CRITICAL, HIGH, MEDIUM, LOW
    }
}
