package com.bpmnstudio.runtime.api;

import java.util.Map;

/**
 * Palette contribution entry provided by a runtime extension (FR-08).
 */
public record PaletteEntryDescriptor(
        String id,
        String group,
        String label,
        String bpmnLocalName,
        String customTaskId,
        Map<String, String> defaultAttributes) {
}
