package com.legacyfirst.agent.service;

import com.legacyfirst.agent.engine.ChecklistBuilder;
import com.legacyfirst.agent.engine.RiskEngine;
import com.legacyfirst.agent.model.*;
import com.legacyfirst.agent.util.SnippetStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Orchestrates the full analysis + migration pipeline:
 *
 *   AnalyzeRequest
 *       → LLM Code Analyser (AnthropicLlmService)
 *       → Risk Engine       (RiskEngine)
 *       → Checklist Builder (ChecklistBuilder)
 *       → Stored as MigrationReport
 *
 * FR-1, FR-2, FR-3, FR-4, FR-5, FR-6 all flow through here.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModernizationService {

    private final AnthropicLlmService llmService;
    private final RiskEngine riskEngine;
    private final ChecklistBuilder checklistBuilder;
    private final SnippetStore snippetStore;

    @Value("${modernization.target-framework}")
    private String targetFramework;

    // -----------------------------------------------------------------------
    // POST /analyze  (FR-1, FR-2, FR-3, FR-5)
    // -----------------------------------------------------------------------

    public MigrationReport analyze(AnalyzeRequest request) {
        String snippetId = snippetStore.generateId();
        log.info("[{}] Starting analysis — module={}, language={}", snippetId, request.getModuleName(), request.getLanguage());

        // Step 1 — LLM analysis (FR-2)
        CodeAnalysis analysis = llmService.analyzeCode(
                request.getLanguage(),
                request.getCodeSnippet(),
                request.getModuleName()
        );
        log.debug("[{}] LLM analysis complete — patterns={}, complexity={}",
                snippetId, analysis.getIdentifiedPatterns(), analysis.getComplexityScore());

        // Step 2 — Rule-based risk assessment (FR-3)
        RiskAssessment risk = riskEngine.assess(request.getCodeSnippet());
        log.debug("[{}] Risk assessment — level={}", snippetId, risk.getRiskLevel());

        // Step 3 — Migration checklist (FR-5)
        var checklist = checklistBuilder.build(
                request.getModuleName(),
                analysis.getIdentifiedPatterns(),
                risk.getRiskReasons()
        );

        // Step 4 — Determine migration status
        MigrationReport.MigrationStatus status = determineMigrationStatus(risk.getRiskLevel());

        // Step 5 — Assemble report (FR-6) — no modernized_code yet (use POST /migrate for that)
        MigrationReport report = MigrationReport.builder()
                .snippetId(snippetId)
                .originalLanguage(request.getLanguage())
                .moduleName(request.getModuleName())
                .analysis(analysis)
                .riskAssessment(risk)
                .modernizedCode(null)  // populated by POST /migrate
                .migrationChecklist(checklist)
                .targetFramework(targetFramework)
                .migrationStatus(status)
                .createdAt(Instant.now())
                .build();

        snippetStore.save(snippetId, report);
        log.info("[{}] Analysis complete — status={}", snippetId, status);
        return report;
    }

    // -----------------------------------------------------------------------
    // POST /migrate/{snippetId}  (FR-4)
    // -----------------------------------------------------------------------

    public Optional<MigrationReport> migrate(String snippetId, String originalCode) {
        Optional<MigrationReport> existing = snippetStore.findById(snippetId);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        MigrationReport report = existing.get();
        log.info("[{}] Generating modern code — module={}", snippetId, report.getModuleName());

        String modernCode = llmService.generateModernCode(
                report.getOriginalLanguage(),
                originalCode,
                report.getModuleName(),
                report.getAnalysis().getIdentifiedPatterns()
        );

        // Update report with modernized code
        MigrationReport updated = MigrationReport.builder()
                .snippetId(report.getSnippetId())
                .originalLanguage(report.getOriginalLanguage())
                .moduleName(report.getModuleName())
                .analysis(report.getAnalysis())
                .riskAssessment(report.getRiskAssessment())
                .modernizedCode(modernCode)
                .migrationChecklist(report.getMigrationChecklist())
                .targetFramework(report.getTargetFramework())
                .migrationStatus(MigrationReport.MigrationStatus.READY)
                .createdAt(report.getCreatedAt())
                .build();

        snippetStore.save(snippetId, updated);
        log.info("[{}] Modern code generation complete", snippetId);
        return Optional.of(updated);
    }

    // -----------------------------------------------------------------------
    // GET /report/{snippetId}  (FR-6)
    // -----------------------------------------------------------------------

    public Optional<MigrationReport> getReport(String snippetId) {
        return snippetStore.findById(snippetId);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private MigrationReport.MigrationStatus determineMigrationStatus(RiskAssessment.RiskLevel riskLevel) {
        return switch (riskLevel) {
            case CRITICAL -> MigrationReport.MigrationStatus.BLOCKED;
            case HIGH     -> MigrationReport.MigrationStatus.NEEDS_REVIEW;
            default       -> MigrationReport.MigrationStatus.READY;
        };
    }
}
