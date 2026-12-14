package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;

/**
 * Text rules shared by the expression editor and the Ctrl+Space proposals. Pure string logic, no widgets.
 *
 * <p>A variable is inserted as its bare name when the caret is already inside {@code ${...}} or {@code #{...}}, and
 * wrapped in {@code ${...}} otherwise.
 */
final class ExpressionAssist {

    private static final List<String> OPERATORS = List.of("==", "!=", "<=", ">=", "&&", "||");

    private ExpressionAssist() {
    }

    /** The text to insert for a variable at the caret: the bare name inside an expression, otherwise ${name}. */
    static String insertion(String name, String text, int caret) {
        return insideExpression(text, caret) ? name : "${" + name + "}";
    }

    /** True when the caret is after an opening {@code ${} or {@code #{} that is not closed before the caret. */
    static boolean insideExpression(String text, int caret) {
        if (text == null) {
            return false;
        }
        int end = Math.max(0, Math.min(caret, text.length()));
        int open = Math.max(text.lastIndexOf("${", end - 2), text.lastIndexOf("#{", end - 2));
        if (end < 2 || open < 0) {
            return false;
        }
        int close = text.indexOf('}', open + 2);
        return close < 0 || close >= end;
    }

    /** Start of the identifier (letters, digits, underscore, dot) that ends at the caret. */
    static int wordStart(String text, int caret) {
        int i = Math.max(0, Math.min(caret, text.length()));
        while (i > 0) {
            char c = text.charAt(i - 1);
            if (!Character.isJavaIdentifierPart(c) && c != '.') {
                break;
            }
            i--;
        }
        return i;
    }

    /**
     * Style ranges for an expression: the {@code ${} and {@code #{} delimiters and their closing brace in bold and the
     * muted color, quoted strings in the string color, and the comparison and logical operators inside an expression
     * in bold. Ranges are in document order and do not overlap.
     */
    static StyleRange[] highlight(String text, Color muted, Color string) {
        List<StyleRange> out = new ArrayList<>();
        int depth = 0;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (startsWith(text, i, "${") || startsWith(text, i, "#{")) {
                out.add(new StyleRange(i, 2, muted, null, SWT.BOLD));
                depth++;
                i += 2;
            } else if (c == '}' && depth > 0) {
                out.add(new StyleRange(i, 1, muted, null, SWT.BOLD));
                depth--;
                i++;
            } else if (c == '\'' || c == '"') {
                int end = i + 1;
                while (end < text.length() && text.charAt(end) != c) {
                    end++;
                }
                int stop = Math.min(end, text.length() - 1);
                out.add(new StyleRange(i, stop - i + 1, string, null));
                i = stop + 1;
            } else if (depth > 0 && operatorAt(text, i)) {
                out.add(new StyleRange(i, 2, null, null, SWT.BOLD));
                i += 2;
            } else {
                i++;
            }
        }
        return out.toArray(StyleRange[]::new);
    }

    private static boolean operatorAt(String text, int i) {
        for (String op : OPERATORS) {
            if (startsWith(text, i, op)) {
                return true;
            }
        }
        return false;
    }

    private static boolean startsWith(String text, int at, String prefix) {
        return text.startsWith(prefix, at);
    }
}
