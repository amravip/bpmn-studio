package com.bpmnstudio.core.properties;

import java.util.Objects;

/**
 * A variable that an expression of an element can read, offered by the expression editor and the Ctrl+Space proposals.
 *
 * @param name the variable name as written in an expression, for example {@code initiator}
 * @param type a short type or kind label, for example "Process variable" or "Built-in", may be blank
 * @param description one line on where the value comes from, may be blank
 * @param source the group the variable is listed under, for example "Process" or "Multi-instance"
 */
public record ExpressionVariable(String name, String type, String description, String source) {

    public ExpressionVariable {
        Objects.requireNonNull(name, "name");
        type = type == null ? "" : type;
        description = description == null ? "" : description;
        source = source == null || source.isBlank() ? "Other" : source;
    }
}
