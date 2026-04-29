package com.legacyfirst.agent.engine;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a contextual migration checklist (FR-5)
 * based on patterns detected by the LLM analyser and risk engine.
 */
@Component
public class ChecklistBuilder {

    public List<String> build(String moduleName, List<String> patterns, List<String> riskReasons) {
        List<String> checklist = new ArrayList<>();

        // Base items always present
        checklist.add("Add unit tests for [" + moduleName + "] covering edge cases and boundary values");
        checklist.add("Add integration tests for [" + moduleName + "] covering happy path and error scenarios");
        checklist.add("Document [" + moduleName + "] with Javadoc and inline comments");
        checklist.add("Configure CI/CD pipeline for automated build and test execution");

        // Pattern-specific items
        if (containsPattern(patterns, "HARDCODED_CONFIG") || containsPattern(patterns, "HARDCODED_CREDENTIALS")) {
            checklist.add("Replace hardcoded DB connection string with environment variable (e.g., SPRING_DATASOURCE_URL)");
            checklist.add("Store credentials in a secrets manager (e.g., AWS Secrets Manager, HashiCorp Vault)");
            checklist.add("Add @Value or @ConfigurationProperties injection for all configuration");
        }

        if (containsPattern(patterns, "RAW_SQL")) {
            checklist.add("Replace raw SQL queries with JPA Repository methods or @Query annotations");
            checklist.add("Add ORM-based parameterised query — use Spring Data JPA or NamedParameterJdbcTemplate");
            checklist.add("Enable query logging (spring.jpa.show-sql=true) for validation during migration");
        }

        if (containsPattern(patterns, "NO_ERROR_HANDLING") || containsPattern(patterns, "SILENT_ERROR_SUPPRESSION")) {
            checklist.add("Add try-catch / exception handling around all DB and external service operations");
            checklist.add("Replace 'On Error Resume Next' with structured @ExceptionHandler and @ControllerAdvice");
            checklist.add("Add SLF4J logging for all caught exceptions with stack traces");
        }

        if (containsPattern(patterns, "MAGIC_NUMBER")) {
            checklist.add("Replace magic numbers with named constants or @Value-injected configuration properties");
        }

        if (containsPattern(patterns, "TIGHT_COUPLING")) {
            checklist.add("Refactor tightly coupled components to use dependency injection (@Autowired / constructor injection)");
            checklist.add("Introduce service interfaces to decouple implementation from caller");
        }

        if (containsPattern(patterns, "GOD_CLASS")) {
            checklist.add("Split God Class into focused single-responsibility services following SOLID principles");
        }

        if (containsPattern(patterns, "NO_INPUT_VALIDATION")) {
            checklist.add("Add Bean Validation annotations (@NotNull, @NotBlank, @Min, @Max) to request DTOs");
            checklist.add("Add @Validated to controller methods and a global @ExceptionHandler for ConstraintViolationException");
        }

        if (containsPattern(patterns, "DEAD_CODE")) {
            checklist.add("Remove identified dead code after confirming it is no longer reachable");
            checklist.add("Run static analysis (SonarQube / SpotBugs) to confirm no other dead code exists");
        }

        // Risk-reason specific items
        for (String reason : riskReasons) {
            if (reason.contains("SQL injection")) {
                checklist.add("Run OWASP dependency-check to identify any SQL injection vulnerabilities");
            }
        }

        return checklist;
    }

    private boolean containsPattern(List<String> patterns, String target) {
        return patterns != null && patterns.stream()
                .anyMatch(p -> p != null && p.toUpperCase().contains(target.toUpperCase()));
    }
}
