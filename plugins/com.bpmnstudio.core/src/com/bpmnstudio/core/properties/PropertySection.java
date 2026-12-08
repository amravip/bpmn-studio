package com.bpmnstudio.core.properties;

import java.util.List;

/** A titled group of fields shown together in the properties view. */
public record PropertySection(String id, String title, List<PropertyField> fields) {

    public PropertySection {
        fields = List.copyOf(fields);
    }
}
