package com.bpmnstudio.core.properties;

/** One option of a {@link PropertyField.ChoiceField} or {@link PropertyField.ReferenceField}. */
public record Choice(String value, String label) {
}
