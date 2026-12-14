package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.w3c.dom.Element;

import com.bpmnstudio.core.properties.PropertyField.Row;

/**
 * Engine-neutral helpers that map table rows onto existing XML elements.
 *
 * <p>Every row carries a hidden {@code _ref} cell holding the index of the original element it was
 * built from. {@link #rewrite} reuses that element (updated in place), so unknown attributes and child
 * elements survive an edit; rows without a valid reference get a freshly created element.
 */
public final class TableRows {

    /** Name of the hidden cell that stores the original element index. */
    public static final String REF = "_ref";

    private TableRows() {
    }

    /**
     * Index from a row's hidden {@code _ref} cell into the current originals, or -1 when absent or stale.
     */
    public static int refIndex(Row row, int size) {
        String ref = row.get(REF);
        if (ref.isBlank()) {
            return -1;
        }
        try {
            int i = Integer.parseInt(ref);
            return i >= 0 && i < size ? i : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Builds the new element list for a table: a row with a valid {@code _ref} reuses that original
     * element (updated in place, so unknown attributes and children survive); other rows get a new element.
     * Each original is reused at most once.
     */
    public static List<Element> rewrite(List<Element> originals, List<Row> rows,
                                        Supplier<Element> factory, BiConsumer<Element, Row> update) {
        List<Element> out = new ArrayList<>();
        Set<Integer> used = new HashSet<>();
        for (Row row : rows) {
            int idx = refIndex(row, originals.size());
            Element e = (idx >= 0 && used.add(idx)) ? originals.get(idx) : factory.get();
            update.accept(e, row);
            out.add(e);
        }
        return out;
    }

    /** Stable text key of rows (hidden cells and empty values ignored) used to detect no-op edits. */
    public static String key(List<Row> rows) {
        StringBuilder sb = new StringBuilder();
        for (Row r : rows) {
            sb.append('{');
            for (Map.Entry<String, String> e : new TreeMap<>(r.cells()).entrySet()) {
                if (!e.getKey().startsWith("_") && !e.getValue().isEmpty()) {
                    sb.append(e.getKey()).append('=').append(e.getValue()).append(';');
                }
            }
            sb.append(key(r.nested())).append('}');
        }
        return sb.toString();
    }

    /** Copy of the cells with the hidden reference added. */
    public static Row withRef(Map<String, String> cells, List<Row> nested, int index) {
        Map<String, String> c = new TreeMap<>(cells);
        c.put(REF, Integer.toString(index));
        return new Row(c, nested);
    }
}
