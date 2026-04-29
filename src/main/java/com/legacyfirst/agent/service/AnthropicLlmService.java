package com.legacyfirst.agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legacyfirst.agent.model.CodeAnalysis;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * HTTP client for Anthropic Claude API.
 * Handles FR-2 (LLM Code Analysis) and FR-4 (Modern Code Generation).
 * All config loaded from environment variables (NFR-5).
 */
@Slf4j
@Service
public class AnthropicLlmService {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Value("${anthropic.api.key}")
    private String apiKey;

    @Value("${anthropic.api.url}")
    private String apiUrl;

    @Value("${anthropic.api.model}")
    private String model;

    @Value("${anthropic.api.max-tokens}")
    private int maxTokens;

    @Value("${modernization.target-framework}")
    private String targetFramework;

    public AnthropicLlmService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    // -----------------------------------------------------------------------
    // FR-2: LLM Code Analysis
    // -----------------------------------------------------------------------

    public CodeAnalysis analyzeCode(String language, String codeSnippet, String moduleName) {
        String systemPrompt = """
                You are an expert legacy code analyst specialising in VB6, Classic ASP, JavaEE, and COBOL systems.
                Your job is to analyse legacy code snippets and return ONLY a valid JSON object — no explanation, no markdown.

                Return this exact JSON structure:
                {
                  "summary": "plain-English explanation of what this code does",
                  "identified_patterns": ["PATTERN_1", "PATTERN_2"],
                  "complexity_score": <integer 1-10>,
                  "language_detected": "detected language"
                }

                Detectable patterns (use these exact names):
                GOD_CLASS, HARDCODED_CONFIG, HARDCODED_CREDENTIALS, MAGIC_NUMBER,
                TIGHT_COUPLING, NO_ERROR_HANDLING, SILENT_ERROR_SUPPRESSION,
                RAW_SQL, DEAD_CODE, NO_INPUT_VALIDATION, LONG_METHOD
                """;

        String userMessage = String.format(
                "Language: %s\nModule: %s\n\nCode:\n```\n%s\n```\n\nAnalyse this legacy code and return JSON only.",
                language, moduleName, codeSnippet
        );

        String responseText = callClaude(systemPrompt, userMessage);
        return parseCodeAnalysis(responseText, language);
    }

    // -----------------------------------------------------------------------
    // FR-4: Modern Code Generation
    // -----------------------------------------------------------------------

    public String generateModernCode(String language, String codeSnippet,
                                      String moduleName, List<String> patterns) {
        String systemPrompt = String.format("""
                You are a senior software architect converting legacy %s code to modern %s.
                Generate clean, production-ready code with:
                - Proper dependency injection
                - Exception handling with try-catch
                - Parameterised queries (never string-concatenated SQL)
                - No hardcoded credentials (use @Value or environment variables)
                - Input validation annotations
                - SLF4J logging
                - Inline comments explaining EVERY significant change made

                Return ONLY the code — no explanation, no markdown fences.
                """, language, targetFramework);

        String userMessage = String.format(
                "Module: %s\nDetected anti-patterns: %s\n\nLegacy code:\n%s\n\nGenerate equivalent modern %s code.",
                moduleName, String.join(", ", patterns), codeSnippet, targetFramework
        );

        return callClaude(systemPrompt, userMessage);
    }

    // -----------------------------------------------------------------------
    // Core HTTP call
    // -----------------------------------------------------------------------

    private String callClaude(String systemPrompt, String userMessage) {
        try {
            String requestBody = objectMapper.writeValueAsString(new java.util.HashMap<>() {{
                put("model", model);
                put("max_tokens", maxTokens);
                put("system", systemPrompt);
                put("messages", List.of(new java.util.HashMap<>() {{
                    put("role", "user");
                    put("content", userMessage);
                }}));
            }});

            Request request = new Request.Builder()
                    .url(apiUrl)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody, JSON_MEDIA_TYPE))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    log.error("Anthropic API error: HTTP {} - {}", response.code(), response.message());
                    throw new RuntimeException("LLM API call failed with status: " + response.code());
                }

                String body = response.body() != null ? response.body().string() : "";
                JsonNode root = objectMapper.readTree(body);
                return root.path("content").get(0).path("text").asText();
            }

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error calling Anthropic API", e);
            throw new RuntimeException("LLM service unavailable: " + e.getMessage(), e);
        }
    }

    // -----------------------------------------------------------------------
    // Parse helpers
    // -----------------------------------------------------------------------

    private CodeAnalysis parseCodeAnalysis(String rawResponse, String fallbackLanguage) {
        try {
            // Strip markdown fences if present
            String clean = rawResponse
                    .replaceAll("(?s)```json\\s*", "")
                    .replaceAll("(?s)```\\s*", "")
                    .trim();

            JsonNode node = objectMapper.readTree(clean);

            List<String> patterns = new ArrayList<>();
            node.path("identified_patterns").forEach(p -> patterns.add(p.asText()));

            return CodeAnalysis.builder()
                    .summary(node.path("summary").asText("Unable to parse summary"))
                    .identifiedPatterns(patterns)
                    .complexityScore(node.path("complexity_score").asInt(5))
                    .languageDetected(node.path("language_detected").asText(fallbackLanguage))
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse LLM code analysis response: {}", rawResponse, e);
            return CodeAnalysis.builder()
                    .summary("LLM analysis parsing failed. Raw response logged.")
                    .identifiedPatterns(List.of())
                    .complexityScore(5)
                    .languageDetected(fallbackLanguage)
                    .build();
        }
    }
}
