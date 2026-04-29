package com.legacyfirst.agent.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CodeAnalysis {

    private String summary;

    @JsonProperty("identified_patterns")
    private List<String> identifiedPatterns;

    @JsonProperty("complexity_score")
    private int complexityScore;

    @JsonProperty("language_detected")
    private String languageDetected;
}
