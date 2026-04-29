# Legacy Modernisation Agent — Java Spring Boot

> **LegacyFirst Financial Services** | AI-powered Legacy Code Modernisation REST API

---

## Architecture Overview

```
POST /analyze
    │
    ├── AnthropicLlmService   → LLM Code Analysis (FR-2)
    │                            summary, patterns[], complexity_score
    ├── RiskEngine            → Rule-based Risk Assessment (FR-3)
    │                            CRITICAL / HIGH / MEDIUM / LOW
    ├── ChecklistBuilder      → Migration Checklist (FR-5)
    │                            actionable tasks per pattern
    └── SnippetStore          → In-memory storage (NFR-4)
                                 keyed by UUID snippet_id

POST /migrate/{snippetId}
    └── AnthropicLlmService   → Modern Code Generation (FR-4)
                                 Java/Spring Boot with inline comments

GET /report/{snippetId}       → Full Migration Report (FR-6)
GET /patterns                 → Anti-Pattern Catalog (FR-7)
```

---

## Prerequisites

- Java 17+
- Maven 3.8+
- Anthropic API Key (`claude-3-5-sonnet`)

---

## Setup & Run

### 1. Clone and set environment variable

```bash
export ANTHROPIC_API_KEY=sk-ant-your-key-here
```

### 2. Build

```bash
cd legacy-modernization-agent
mvn clean package -DskipTests
```

### 3. Run

```bash
java -jar target/legacy-modernization-agent-1.0.0.jar
```

Or with Maven:

```bash
mvn spring-boot:run
```

Server starts at: `http://localhost:8080`

---

## API Reference

### POST /analyze
Submit a legacy code snippet for LLM analysis + risk assessment.

**Request:**
```json
{
  "language": "VB6",
  "code_snippet": "Dim conn As New ADODB.Connection\nconn.Open \"Provider=SQLOLEDB;Server=192.168.1.10;Database=LoanDB;UID=sa;PWD=Admin123\"\n...",
  "module_name": "LoanProcessor",
  "description": "Legacy loan processing module"
}
```

**Response (200):**
```json
{
  "snippet_id": "3f8a9b2c-...",
  "module_name": "LoanProcessor",
  "summary": "Connects to a SQL Server database with hardcoded credentials and executes a raw SELECT query...",
  "identified_patterns": ["HARDCODED_CONFIG", "RAW_SQL", "NO_ERROR_HANDLING"],
  "complexity_score": 6,
  "language_detected": "VB6",
  "risk_level": "CRITICAL",
  "risk_reasons": ["HARDCODED_CREDENTIALS: Hardcoded connection string detected..."],
  "migration_status": "BLOCKED",
  "timestamp": "2026-04-29T10:00:00Z"
}
```

**Response (422 — missing field):**
```json
{
  "error": "VALIDATION_ERROR",
  "message": "Request validation failed. See 'field_errors' for details.",
  "field_errors": [
    { "field": "code_snippet", "message": "code_snippet is required and must not be blank" }
  ]
}
```

---

### POST /migrate/{snippetId}
Generate modernised Java/Spring Boot code for a previously analysed snippet.

**Request:**
```json
{
  "code_snippet": "<original legacy code here>"
}
```

**Response (200):**
```json
{
  "snippet_id": "3f8a9b2c-...",
  "module_name": "LoanProcessor",
  "target_framework": "Java/Spring Boot",
  "modernized_code": "@Service\npublic class LoanProcessorService { ... }",
  "migration_checklist": [
    "Replace hardcoded DB connection string with environment variable",
    "Add try-catch / exception handling around DB operations",
    "Add unit tests for [LoanProcessor] covering edge cases"
  ],
  "migration_status": "READY"
}
```

---

### GET /report/{snippetId}
Retrieve the full structured migration report.

**Response (200):** Full `MigrationReport` JSON object.

---

### GET /patterns
List all detectable anti-patterns.

**Response (200):**
```json
[
  {
    "name": "HARDCODED_CREDENTIALS",
    "description": "Database passwords or API keys are hardcoded in source code.",
    "severity": "CRITICAL",
    "remediationHint": "Move to environment variables or a secrets manager immediately."
  },
  ...
]
```

---

## Testing

```bash
mvn test
```

Tests cover:
- `RiskEngineTest` — AC-2 (CRITICAL for hardcoded credentials), AC-4 (MEDIUM for On Error Resume Next)
- `ChecklistBuilderTest` — AC-4 checklist items, module-specific tasks

---

## Test with Mock Snippets (from assessment)

### Snippet 1 — VB6 DB Call (HARDCODED_CONFIG, RAW_SQL, NO_ERROR_HANDLING)
```bash
curl -X POST http://localhost:8080/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "language": "VB6",
    "module_name": "LoanProcessor",
    "code_snippet": "'\'' VB6 - Legacy Loan Processing Module\nDim conn As New ADODB.Connection\nconn.Open \"Provider=SQLOLEDB;Server=192.168.1.10;Database=LoanDB;UID=sa;PWD=Admin123\"\nDim rs As New ADODB.Recordset\nrs.Open \"SELECT * FROM Loans WHERE Status = '\''PENDING'\''\", conn\nDo While Not rs.EOF\n  If rs(\"Amount\") > 50000 Then\n    rs(\"Status\") = \"HIGH_RISK\"\n    rs.Update\n  End If\n  rs.MoveNext\nLoop"
  }'
```

### Snippet 2 — Interest Calculator (NO_INPUT_VALIDATION, MAGIC_NUMBER)
```bash
curl -X POST http://localhost:8080/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "language": "Classic ASP",
    "module_name": "InterestCalculator",
    "code_snippet": "rate = Request.Form(\"rate\")\nprincipal = Request.Form(\"principal\")\nmonths = Request.Form(\"months\")\nDim interest\ninterest = principal * rate * months / 1200\nResponse.Write \"Monthly Interest: \" & interest"
  }'
```

### Snippet 3 — Credit Check (SILENT_ERROR_SUPPRESSION, TIGHT_COUPLING)
```bash
curl -X POST http://localhost:8080/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "language": "VB6",
    "module_name": "CreditCheck",
    "code_snippet": "On Error Resume Next\nDim custID As Integer\ncustID = CInt(inputID)\nCall CheckCreditScore(custID)\nIf Err.Number <> 0 Then\n  '\'' Silently ignore all errors\nEnd If\nErr.Clear"
  }'
```

---

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `ANTHROPIC_API_KEY` | ✅ Yes | Your Anthropic Claude API key |
| `SERVER_PORT` | Optional | Default: 8080 |

---

## Non-Functional Requirements Met

| NFR | Implementation |
|---|---|
| NFR-1 Performance | OkHttp connection pooling; LLM timeout 60s |
| NFR-2 Code Quality | Modular: separate service/engine/controller/model packages |
| NFR-3 Error Handling | `GlobalExceptionHandler` — HTTP 422 on bad input, never crashes |
| NFR-4 Traceability | UUID `snippet_id` generated per request; all requests logged with module_name |
| NFR-5 Configuration | All keys via `@Value` + env variables — never hardcoded |
