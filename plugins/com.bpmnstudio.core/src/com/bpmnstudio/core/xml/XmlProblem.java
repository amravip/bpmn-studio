package com.bpmnstudio.core.xml;

import java.util.Locale;

import org.xml.sax.SAXParseException;

/**
 * Describes why a BPMN file could not be loaded, with the line and column of a well-formedness error when there is
 * one. Used by the editor's recovery mode, which shows the problem and offers the XML source for repair.
 *
 * <p>A problem is <em>repairable</em> when the XML itself is at fault (not well formed, or not a BPMN
 * {@code definitions} root). Security rejections (DOCTYPE declarations, size and nesting limits) are not repairable
 * in the diagram: the source may only be shown, never offered for diagram editing (NFR-08).
 *
 * @param line 1-based line of the error, or 0 when unknown
 * @param column 1-based column of the error, or 0 when unknown
 * @param message the parser or loader message, without exception class names
 * @param repairable false for security rejections
 */
public record XmlProblem(int line, int column, String message, boolean repairable) {

    /** Describes a load failure, looking through the cause chain for the parser's line and column. */
    public static XmlProblem describe(Throwable error) {
        if (error == null) {
            return new XmlProblem(0, 0, "Unknown error", true);
        }
        SAXParseException parse = null;
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SAXParseException spe) {
                parse = spe;
                break;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        String message = parse != null && parse.getMessage() != null ? parse.getMessage() : error.getMessage();
        if (message == null || message.isBlank()) {
            message = error.getClass().getSimpleName();
        }
        int line = parse == null ? 0 : Math.max(0, parse.getLineNumber());
        int column = parse == null ? 0 : Math.max(0, parse.getColumnNumber());
        return new XmlProblem(line, column, message, !isSecurityRejection(message));
    }

    /** True for DOCTYPE declarations and the size and nesting limits of {@code XmlSecurity}. */
    static boolean isSecurityRejection(String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.contains("doctype")
                || lower.contains("security limit")
                || lower.contains("exceeds maximum allowed size");
    }

    /** A short human-readable location, such as "line 3, column 7", or an empty string when unknown. */
    public String location() {
        if (line <= 0) {
            return "";
        }
        return column > 0 ? "line " + line + ", column " + column : "line " + line;
    }
}
