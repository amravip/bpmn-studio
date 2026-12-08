package com.bpmnstudio.core.validation;

import java.util.Objects;

/**
 * Immutable diagnostic issue reported by core or runtime validators (FR-06).
 */
public record ValidationIssue(
        String ruleId,
        ValidationSeverity severity,
        ValidationCategory category,
        String elementId,
        String message,
        String quickFixHint) {

    public ValidationIssue {
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(message, "message");
    }

    public static ValidationIssue error(String ruleId, ValidationCategory category, String elementId, String message) {
        return new ValidationIssue(ruleId, ValidationSeverity.ERROR, category, elementId, message, null);
    }

    public static ValidationIssue warning(String ruleId, ValidationCategory category, String elementId, String message) {
        return new ValidationIssue(ruleId, ValidationSeverity.WARNING, category, elementId, message, null);
    }

    public static ValidationIssue info(String ruleId, ValidationCategory category, String elementId, String message, String quickFixHint) {
        return new ValidationIssue(ruleId, ValidationSeverity.INFO, category, elementId, message, quickFixHint);
    }
}
