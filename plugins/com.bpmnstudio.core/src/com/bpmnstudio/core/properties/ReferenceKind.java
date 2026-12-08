package com.bpmnstudio.core.properties;

/** Kind of global definition a reference field points at. */
public enum ReferenceKind {
    MESSAGE("message", "Message"),
    SIGNAL("signal", "Signal"),
    ERROR("error", "Error"),
    ESCALATION("escalation", "Escalation"),
    PROCESS("process", "Process");

    private final String elementName;
    private final String idPrefix;

    ReferenceKind(String elementName, String idPrefix) {
        this.elementName = elementName;
        this.idPrefix = idPrefix;
    }

    /** Local name of the BPMN element, e.g. {@code message}. */
    public String elementName() {
        return elementName;
    }

    /** Prefix for generated ids, e.g. {@code Message} gives {@code Message_1}. */
    public String idPrefix() {
        return idPrefix;
    }
}
