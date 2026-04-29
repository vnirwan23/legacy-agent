package com.legacyfirst.agent;

import com.legacyfirst.agent.engine.RiskEngine;
import com.legacyfirst.agent.model.RiskAssessment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the rule-based RiskEngine.
 * Covers Acceptance Criteria AC-2 and AC-4.
 */
class RiskEngineTest {

    private RiskEngine riskEngine;

    @BeforeEach
    void setUp() {
        riskEngine = new RiskEngine();
    }

    // -----------------------------------------------------------------------
    // AC-2: Hardcoded credentials → CRITICAL
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("AC-2: Snippet with hardcoded DB connection string is classified as CRITICAL")
    void givenHardcodedCredentials_whenAssessed_thenCritical() {
        String snippet = """
                Dim conn As New ADODB.Connection
                conn.Open "Provider=SQLOLEDB;Server=192.168.1.10;Database=LoanDB;UID=sa;PWD=Admin123"
                """;

        RiskAssessment result = riskEngine.assess(snippet);

        assertThat(result.getRiskLevel()).isEqualTo(RiskAssessment.RiskLevel.CRITICAL);
        assertThat(result.getRiskReasons())
                .anyMatch(r -> r.contains("HARDCODED_CREDENTIALS"));
    }

    // -----------------------------------------------------------------------
    // AC-4: Silent error suppression → MEDIUM + checklist item
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("AC-4: Snippet with 'On Error Resume Next' produces MEDIUM risk with error-handling reason")
    void givenOnErrorResumeNext_whenAssessed_thenMediumWithErrorHandlingReason() {
        String snippet = """
                On Error Resume Next
                Dim custID As Integer
                custID = CInt(inputID)
                Call CheckCreditScore(custID)
                If Err.Number <> 0 Then
                  ' Silently ignore all errors
                End If
                Err.Clear
                """;

        RiskAssessment result = riskEngine.assess(snippet);

        assertThat(result.getRiskLevel()).isEqualTo(RiskAssessment.RiskLevel.MEDIUM);
        assertThat(result.getRiskReasons())
                .anyMatch(r -> r.contains("NO_ERROR_HANDLING") || r.contains("SILENT_ERROR_SUPPRESSION"));
    }

    @Test
    @DisplayName("Raw SQL without parameterisation is classified as HIGH risk")
    void givenRawSql_whenAssessed_thenHigh() {
        String snippet = """
                rs.Open "SELECT * FROM Loans WHERE Status = 'PENDING'", conn
                """;

        RiskAssessment result = riskEngine.assess(snippet);

        assertThat(result.getRiskLevel()).isEqualTo(RiskAssessment.RiskLevel.HIGH);
        assertThat(result.getRiskReasons())
                .anyMatch(r -> r.contains("RAW_SQL"));
    }

    @Test
    @DisplayName("Clean snippet with no anti-patterns is classified as LOW risk")
    void givenCleanCode_whenAssessed_thenLow() {
        String snippet = """
                public int add(int a, int b) {
                    return a + b;
                }
                """;

        RiskAssessment result = riskEngine.assess(snippet);

        assertThat(result.getRiskLevel()).isEqualTo(RiskAssessment.RiskLevel.LOW);
    }

    @Test
    @DisplayName("CRITICAL risk is not overridden by subsequent HIGH pattern")
    void givenCriticalAndHighPatterns_whenAssessed_thenStillCritical() {
        String snippet = """
                conn.Open "Provider=SQLOLEDB;Server=192.168.1.10;Database=LoanDB;UID=sa;PWD=Admin123"
                rs.Open "SELECT * FROM Loans", conn
                """;

        RiskAssessment result = riskEngine.assess(snippet);

        assertThat(result.getRiskLevel()).isEqualTo(RiskAssessment.RiskLevel.CRITICAL);
    }
}
