package com.legacyfirst.agent.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class MigrationReport {

    @JsonProperty("snippet_id")
    private String snippetId;

    @JsonProperty("original_language")
    private String originalLanguage;

    @JsonProperty("module_name")
    private String moduleName;

    private CodeAnalysis analysis;

    @JsonProperty("risk_assessment")
    private RiskAssessment riskAssessment;

    @JsonProperty("modernized_code")
    private String modernizedCode;

    @JsonProperty("migration_checklist")
    private List<String> migrationChecklist;

    @JsonProperty("target_framework")
    private String targetFramework;

    @JsonProperty("migration_status")
    private MigrationStatus migrationStatus;

    @JsonProperty("created_at")
    private Instant createdAt;

    public enum MigrationStatus {
        READY, NEEDS_REVIEW, BLOCKED
    }
}
