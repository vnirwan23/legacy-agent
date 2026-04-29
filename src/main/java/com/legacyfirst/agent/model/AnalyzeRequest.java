package com.legacyfirst.agent.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnalyzeRequest {

    @NotBlank(message = "language is required and must not be blank")
    private String language;

    @NotBlank(message = "code_snippet is required and must not be blank")
    @JsonProperty("code_snippet")
    private String codeSnippet;

    @NotBlank(message = "module_name is required and must not be blank")
    @JsonProperty("module_name")
    private String moduleName;

    private String description;
}
