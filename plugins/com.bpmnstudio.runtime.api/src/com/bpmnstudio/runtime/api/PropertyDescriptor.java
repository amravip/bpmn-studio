package com.bpmnstudio.runtime.api;

import java.util.List;
import java.util.Set;

/**
 * Typed property descriptor contributed by a target runtime profile (FR-05, FR-08).
 */
public record PropertyDescriptor(
        String id,
        String label,
        String section,
        String namespaceUri,
        String qualifiedAttributeName,
        String localAttributeName,
        FieldType fieldType,
        String defaultValue,
        List<String> allowedValues,
        Set<String> applicableElementTypes,
        String description) {

    public enum FieldType {
        STRING,
        BOOLEAN,
        INTEGER,
        ENUM,
        EXPRESSION,
        JAVA_TYPE
    }

    public boolean appliesTo(String bpmnLocalName) {
        return applicableElementTypes == null || applicableElementTypes.isEmpty()
                || applicableElementTypes.contains("*")
                || applicableElementTypes.contains(bpmnLocalName);
    }
}
