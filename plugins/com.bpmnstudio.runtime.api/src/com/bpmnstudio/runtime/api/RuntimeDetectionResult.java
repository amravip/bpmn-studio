package com.bpmnstudio.runtime.api;

/**
 * Result of automatic target-runtime detection for a BPMN document (FR-07).
 * Confidence >= 80 is considered unambiguous; lower positive values are treated as suggestions.
 */
public record RuntimeDetectionResult(int confidence, String reason) {

    public static final RuntimeDetectionResult NONE = new RuntimeDetectionResult(0, "No runtime indicators detected");

    public boolean isMatch() {
        return confidence > 0;
    }

    public boolean isUnambiguous() {
        return confidence >= 80;
    }
}
