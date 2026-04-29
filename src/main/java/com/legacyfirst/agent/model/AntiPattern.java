package com.legacyfirst.agent.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AntiPattern {
    private String name;
    private String description;
    private String severity;
    private String remediationHint;
}
