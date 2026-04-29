package com.legacyfirst.agent.controller;

import com.legacyfirst.agent.model.AnalyzeRequest;
import com.legacyfirst.agent.model.AntiPattern;
import com.legacyfirst.agent.model.MigrationReport;
import com.legacyfirst.agent.service.AntiPatternCatalogService;
import com.legacyfirst.agent.service.ModernizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * REST API for the Legacy Modernisation Agent.
 *
 * Endpoints (FR-7):
 *   POST /analyze               — Submit legacy snippet; returns analysis + risk
 *   POST /migrate/{snippetId}   — Generate modernized code + checklist
 *   GET  /report/{snippetId}    — Retrieve full migration report
 *   GET  /patterns              — List all detectable anti-patterns
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class ModernizationController {

    private final ModernizationService modernizationService;
    private final AntiPatternCatalogService antiPatternCatalogService;

    // -----------------------------------------------------------------------
    // POST /analyze
    // -----------------------------------------------------------------------

    /**
     * AC-1: Accepts a VB6/ASP/COBOL snippet and returns:
     *   snippet_id, summary, identified_patterns[], complexity_score, risk assessment.
     * AC-6: Returns HTTP 422 when code_snippet is missing/blank.
     */
    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(@Valid @RequestBody AnalyzeRequest request) {
        log.info("POST /analyze — module={}, language={}", request.getModuleName(), request.getLanguage());
        MigrationReport report = modernizationService.analyze(request);

        // Return focused response for /analyze (full report available via GET /report/{id})
        return ResponseEntity.ok(Map.of(
            "snippet_id",          report.getSnippetId(),
            "module_name",         report.getModuleName(),
            "summary",             report.getAnalysis().getSummary(),
            "identified_patterns", report.getAnalysis().getIdentifiedPatterns(),
            "complexity_score",    report.getAnalysis().getComplexityScore(),
            "language_detected",   report.getAnalysis().getLanguageDetected(),
            "risk_level",          report.getRiskAssessment().getRiskLevel(),
            "risk_reasons",        report.getRiskAssessment().getRiskReasons(),
            "migration_status",    report.getMigrationStatus(),
            "timestamp",           Instant.now().toString()
        ));
    }

    // -----------------------------------------------------------------------
    // POST /migrate/{snippetId}
    // -----------------------------------------------------------------------

    /**
     * AC-3: Triggers LLM modern code generation for a previously analysed snippet.
     * Returns modernized_code in target framework with inline change comments.
     */
    @PostMapping("/migrate/{snippetId}")
    public ResponseEntity<?> migrate(
            @PathVariable String snippetId,
            @RequestBody Map<String, String> body) {

        String originalCode = body.get("code_snippet");
        if (originalCode == null || originalCode.isBlank()) {
            return ResponseEntity.unprocessableEntity().body(Map.of(
                "error", "VALIDATION_ERROR",
                "message", "code_snippet is required in request body for migration",
                "field", "code_snippet"
            ));
        }

        log.info("POST /migrate/{}", snippetId);
        return modernizationService.migrate(snippetId, originalCode)
                .map(report -> ResponseEntity.ok(Map.of(
                    "snippet_id",          report.getSnippetId(),
                    "module_name",         report.getModuleName(),
                    "target_framework",    report.getTargetFramework(),
                    "modernized_code",     report.getModernizedCode(),
                    "migration_checklist", report.getMigrationChecklist(),
                    "migration_status",    report.getMigrationStatus()
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    // -----------------------------------------------------------------------
    // GET /report/{snippetId}
    // -----------------------------------------------------------------------

    /**
     * FR-6: Returns the full structured migration report for a snippet.
     */
    @GetMapping("/report/{snippetId}")
    public ResponseEntity<MigrationReport> getReport(@PathVariable String snippetId) {
        log.info("GET /report/{}", snippetId);
        return modernizationService.getReport(snippetId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // -----------------------------------------------------------------------
    // GET /patterns
    // -----------------------------------------------------------------------

    /**
     * AC-5: Returns HTTP 200 with list of all detectable anti-patterns and descriptions.
     */
    @GetMapping("/patterns")
    public ResponseEntity<List<AntiPattern>> getPatterns() {
        log.info("GET /patterns");
        return ResponseEntity.ok(antiPatternCatalogService.getAllPatterns());
    }
}
