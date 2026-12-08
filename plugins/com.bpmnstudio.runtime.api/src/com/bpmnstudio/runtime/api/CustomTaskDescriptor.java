package com.bpmnstudio.runtime.api;

import java.util.Map;

/**
 * Domain-specific custom task definition (such as jBPM Work Item Definitions or third-party tasks) (FR-08, FR-09).
 */
public record CustomTaskDescriptor(
        String id,
        String name,
        String category,
        String baseBpmnType,
        Map<String, String> defaultAttributes,
        Map<String, String> inputParameters,
        Map<String, String> outputParameters,
        String description) {
}
