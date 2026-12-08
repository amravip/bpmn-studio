package com.bpmnstudio.runtime.api;

/**
 * Capability matrix flags distinguishing rendering, creation, editing, preservation,
 * and execution support per BPMN construct (FR-07).
 */
public enum CapabilityLevel {
    RENDER,
    CREATE,
    EDIT,
    PRESERVE,
    EXECUTE
}
