package com.legacyfirst.agent;

import com.legacyfirst.agent.engine.ChecklistBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistBuilderTest {

    private ChecklistBuilder checklistBuilder;

    @BeforeEach
    void setUp() {
        checklistBuilder = new ChecklistBuilder();
    }

    @Test
    @DisplayName("AC-4: Checklist includes try-catch item when NO_ERROR_HANDLING detected")
    void givenNoErrorHandlingPattern_thenChecklistContainsTryCatch() {
        List<String> checklist = checklistBuilder.build(
            "LoanProcessor",
            List.of("SILENT_ERROR_SUPPRESSION"),
            List.of("NO_ERROR_HANDLING: On Error Resume Next detected")
        );

        assertThat(checklist).anyMatch(item ->
            item.toLowerCase().contains("try-catch") || item.toLowerCase().contains("exception handling")
        );
    }

    @Test
    @DisplayName("Checklist always includes unit test item for the module")
    void givenAnyPattern_thenChecklistAlwaysIncludesUnitTest() {
        List<String> checklist = checklistBuilder.build(
            "InterestCalculator",
            List.of("MAGIC_NUMBER"),
            List.of()
        );

        assertThat(checklist).anyMatch(item ->
            item.contains("InterestCalculator") && item.toLowerCase().contains("unit test")
        );
    }

    @Test
    @DisplayName("Checklist includes env variable migration for HARDCODED_CONFIG")
    void givenHardcodedConfig_thenChecklistIncludesEnvVar() {
        List<String> checklist = checklistBuilder.build(
            "DBConnector",
            List.of("HARDCODED_CONFIG", "HARDCODED_CREDENTIALS"),
            List.of()
        );

        assertThat(checklist).anyMatch(item -> item.toLowerCase().contains("environment variable"));
    }
}
