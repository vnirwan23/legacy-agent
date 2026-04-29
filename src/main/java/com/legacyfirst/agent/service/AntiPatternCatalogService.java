package com.legacyfirst.agent.service;

import com.legacyfirst.agent.model.AntiPattern;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Provides the catalog of all detectable anti-patterns (FR-7 GET /patterns).
 */
@Service
public class AntiPatternCatalogService {

    private static final List<AntiPattern> CATALOG = List.of(
        new AntiPattern(
            "GOD_CLASS",
            "A class that knows too much or does too much — violates Single Responsibility Principle.",
            "HIGH",
            "Split into focused service/repository/domain classes using SOLID principles."
        ),
        new AntiPattern(
            "HARDCODED_CONFIG",
            "Configuration values (URLs, ports, timeouts) are embedded directly in the source code.",
            "HIGH",
            "Extract to application.properties / environment variables and inject via @Value."
        ),
        new AntiPattern(
            "HARDCODED_CREDENTIALS",
            "Database passwords, API keys, or secrets are hardcoded in source code.",
            "CRITICAL",
            "Move to environment variables or a secrets manager immediately. Rotate exposed credentials."
        ),
        new AntiPattern(
            "MAGIC_NUMBER",
            "Numeric or string literals appear in code without explanation or named constant.",
            "MEDIUM",
            "Replace with named constants (static final) or @Value-injected configuration properties."
        ),
        new AntiPattern(
            "TIGHT_COUPLING",
            "Components instantiate their own dependencies rather than receiving them via injection.",
            "HIGH",
            "Use Spring constructor injection. Introduce interfaces to decouple implementation."
        ),
        new AntiPattern(
            "NO_ERROR_HANDLING",
            "Operations that can fail have no error handling; exceptions are silently swallowed.",
            "HIGH",
            "Wrap all I/O and DB operations in try-catch. Add @ExceptionHandler + @ControllerAdvice."
        ),
        new AntiPattern(
            "SILENT_ERROR_SUPPRESSION",
            "'On Error Resume Next' (VB6/ASP) or empty catch blocks suppress all errors silently.",
            "HIGH",
            "Replace with structured exception handling and mandatory logging of all caught exceptions."
        ),
        new AntiPattern(
            "RAW_SQL",
            "SQL queries constructed by string concatenation without parameterisation.",
            "CRITICAL",
            "Replace with JPA @Query with named parameters or Spring Data JPA repository methods."
        ),
        new AntiPattern(
            "DEAD_CODE",
            "Code that is unreachable, commented out, or never executed in any code path.",
            "LOW",
            "Delete dead code after confirming with static analysis (SonarQube / SpotBugs)."
        ),
        new AntiPattern(
            "NO_INPUT_VALIDATION",
            "User-supplied input is used directly without sanitisation or validation.",
            "CRITICAL",
            "Add @Valid + Bean Validation annotations to DTOs. Validate before processing."
        ),
        new AntiPattern(
            "LONG_METHOD",
            "Methods exceeding 50 lines with multiple responsibilities — difficult to test and maintain.",
            "MEDIUM",
            "Extract cohesive blocks into private helper methods or separate service classes."
        )
    );

    public List<AntiPattern> getAllPatterns() {
        return CATALOG;
    }
}
