package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Common expression patterns offered in the expression editor. The multi-instance patterns are offered only for the
 * fields of a multi-instance activity, which are the ones whose expressions see the collection and its items.
 */
final class ExpressionSnippets {

    /** One snippet: a menu label and the text inserted at the caret. */
    record Snippet(String label, String template) {
    }

    static final List<Snippet> COMMON = List.of(
            new Snippet("Comparison", "${score >= 700}"),
            new Snippet("Null check", "${variable != null}"),
            new Snippet("Bean method call", "${bean.method(execution)}"),
            new Snippet("Boolean and", "${first && second}"),
            new Snippet("Boolean or", "${first || second}"),
            new Snippet("String equals", "${status == 'APPROVED'}"));

    static final Snippet COLLECTION_CONTAINS = new Snippet("Collection contains", "${items.contains(item)}");

    private ExpressionSnippets() {
    }

    /** The snippets for an expression field with the given label. */
    static List<Snippet> forField(String fieldLabel) {
        List<Snippet> out = new ArrayList<>(COMMON);
        String label = fieldLabel == null ? "" : fieldLabel.toLowerCase(Locale.ROOT);
        if (label.contains("collection") || label.contains("cardinality") || label.contains("completion")) {
            out.add(COLLECTION_CONTAINS);
        }
        return List.copyOf(out);
    }
}
