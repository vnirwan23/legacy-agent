package com.legacyfirst.agent.engine;

import com.legacyfirst.agent.model.RiskAssessment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Hard-coded rule-based risk engine (FR-3).
 * Intentionally NOT LLM-dependent for reliability and determinism.
 *
 * Risk levels (highest wins):
 *   CRITICAL — Hardcoded credentials / connection strings detected
 *   HIGH     — Direct raw SQL calls without ORM / parameterisation
 *   MEDIUM   — No error handling (On Error Resume Next, empty catch blocks)
 *   LOW      — Simple logic with no external dependencies
 */
@Component
public class RiskEngine {

    // -----------------------------------------------------------------------
    // Compiled patterns — reused across requests for performance
    // -----------------------------------------------------------------------

    // CRITICAL: hardcoded credentials / connection strings
    private static final List<Pattern> CRITICAL_PATTERNS = List.of(
        Pattern.compile("(?i)(PWD|Password|pwd=|password=)\\s*[A-Za-z0-9@#$%^&*!]+"),
        Pattern.compile("(?i)Provider=SQLOLEDB"),
        Pattern.compile("(?i)conn(ection)?\\s*[=.]\\s*\"[^\"]*;(Password|PWD)="),
        Pattern.compile("(?i)connectionString\\s*=\\s*\"[^\"]*Password"),
        Pattern.compile("(?i)(api[_-]?key|secret[_-]?key|access[_-]?token)\\s*=\\s*\"[^\"]+\"")
    );

    // HIGH: raw SQL / unparameterised queries
    private static final List<Pattern> HIGH_PATTERNS = List.of(
        Pattern.compile("(?i)rs\\.Open\\s+\"SELECT"),
        Pattern.compile("(?i)Execute\\s+\"(INSERT|UPDATE|DELETE|SELECT)"),
        Pattern.compile("(?i)\"SELECT\\s+\\*\\s+FROM"),
        Pattern.compile("(?i)adodb\\.recordset", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)(Statement|createStatement).*execute(Query|Update)?\\s*\\("),
        Pattern.compile("(?i)\"\\s*(SELECT|INSERT|UPDATE|DELETE).*\"\\s*\\+")  // SQL string concat
    );

    // MEDIUM: no error handling
    private static final List<Pattern> MEDIUM_PATTERNS = List.of(
        Pattern.compile("(?i)On\\s+Error\\s+Resume\\s+Next"),
        Pattern.compile("(?i)Err\\.Clear"),
        Pattern.compile("(?i)catch\\s*\\(.*\\)\\s*\\{\\s*\\}"),          // empty catch
        Pattern.compile("(?i)catch\\s*\\(.*Exception.*\\)\\s*\\{\\s*//") // catch with only comment
    );

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    public RiskAssessment assess(String codeSnippet) {
        List<String> reasons = new ArrayList<>();
        RiskAssessment.RiskLevel highestRisk = RiskAssessment.RiskLevel.LOW;

        // Check CRITICAL
        for (Pattern p : CRITICAL_PATTERNS) {
            if (p.matcher(codeSnippet).find()) {
                highestRisk = RiskAssessment.RiskLevel.CRITICAL;
                reasons.add("HARDCODED_CREDENTIALS: Hardcoded connection string or credential detected. " +
                        "Move to environment variables immediately.");
                break;
            }
        }

        // Check HIGH
        for (Pattern p : HIGH_PATTERNS) {
            if (p.matcher(codeSnippet).find()) {
                if (highestRisk != RiskAssessment.RiskLevel.CRITICAL) {
                    highestRisk = RiskAssessment.RiskLevel.HIGH;
                }
                reasons.add("RAW_SQL: Direct raw SQL execution without ORM or parameterised queries detected. " +
                        "Replace with JPA/JDBC parameterised queries to prevent SQL injection.");
                break;
            }
        }

        // Check MEDIUM
        for (Pattern p : MEDIUM_PATTERNS) {
            if (p.matcher(codeSnippet).find()) {
                if (highestRisk == RiskAssessment.RiskLevel.LOW) {
                    highestRisk = RiskAssessment.RiskLevel.MEDIUM;
                }
                reasons.add("NO_ERROR_HANDLING: Silent error suppression detected (e.g., 'On Error Resume Next'). " +
                        "Wrap operations in proper try-catch blocks with logging.");
                break;
            }
        }

        if (reasons.isEmpty()) {
            reasons.add("No critical anti-patterns detected by rule engine. Manual review still recommended.");
        }

        return RiskAssessment.builder()
                .riskLevel(highestRisk)
                .riskReasons(reasons)
                .build();
    }
}
