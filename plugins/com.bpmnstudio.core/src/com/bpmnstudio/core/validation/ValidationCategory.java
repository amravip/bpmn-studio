package com.bpmnstudio.core.validation;

/**
 * Distinct validation layers mandated by FR-06.
 */
public enum ValidationCategory {
    XML_WELL_FORMEDNESS,
    BPMN_SCHEMA,
    BPMN_SEMANTIC,
    RUNTIME
}
