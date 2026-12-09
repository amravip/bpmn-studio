package com.bpmnstudio.core.properties;

import com.bpmnstudio.core.properties.PropertyField.Feedback;

/**
 * Engine-neutral checks shared by the property sections and validators for text that may hold an expression.
 */
public final class ExpressionFeedback {

    private ExpressionFeedback() {
    }

    /**
     * An error when the text opens an expression ({@code ${} or {@code #{}) and its braces do not balance, otherwise
     * null. Text without an expression opener is never reported.
     */
    public static Feedback braces(String text) {
        if (text == null || (!text.contains("${") && !text.contains("#{"))) {
            return null;
        }
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth < 0) {
                    return new Feedback(Feedback.Level.ERROR,
                            "A '}' has no matching '${' or '#{'. Remove it or add the opening part.");
                }
            }
        }
        if (depth > 0) {
            return new Feedback(Feedback.Level.ERROR,
                    "A '${' or '#{' is not closed. Add the missing '}' at the end, e.g. ${dueDate}.");
        }
        return null;
    }

    /** Blank or a whole number; an error otherwise. */
    public static Feedback wholeNumber(String text) {
        String v = text == null ? "" : text.trim();
        if (v.isEmpty() || v.matches("-?\\d+")) {
            return null;
        }
        return new Feedback(Feedback.Level.ERROR, "Use a whole number, e.g. 3.");
    }

    /** Blank, a whole number, or an expression (checked for balanced braces). */
    public static Feedback wholeNumberOrExpression(String text) {
        String v = text == null ? "" : text.trim();
        if (v.contains("${") || v.contains("#{")) {
            return braces(v);
        }
        if (v.isEmpty() || v.matches("-?\\d+")) {
            return null;
        }
        return new Feedback(Feedback.Level.ERROR,
                "Use a whole number, e.g. 3, or an expression such as ${items.size()}.");
    }
}
