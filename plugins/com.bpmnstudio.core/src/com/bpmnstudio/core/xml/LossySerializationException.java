package com.bpmnstudio.core.xml;

/**
 * Thrown when a graphical update or serialization would silently drop protected
 * namespaces, vendor extensions, or non-process root definitions (FR-04, NFR-04).
 */
public class LossySerializationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LossySerializationException(String message) {
        super(message);
    }

    public LossySerializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
