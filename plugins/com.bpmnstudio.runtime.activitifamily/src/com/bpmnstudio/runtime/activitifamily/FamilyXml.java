package com.bpmnstudio.runtime.activitifamily;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.properties.ExtensionElements;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.VendorNamespace;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/** Namespace-aware DOM helpers for the vendor extensions of one {@link ActivitiDialect}. */
final class FamilyXml {

    private FamilyXml() {
    }

    /** Attribute in the dialect namespace, e.g. {@code activiti:class}. */
    static String qAttr(Element el, ActivitiDialect d, String local) {
        return el.getAttributeNS(d.namespaceUri(), local);
    }

    /** Sets or removes a dialect-namespace attribute. Must run inside an undoable command. */
    static void putQAttr(Element el, ActivitiDialect d, String local, String value) {
        VendorNamespace.setAttribute(el, d.namespaceUri(), d.preferredPrefix(), local, value);
    }

    /** Unqualified attribute, e.g. {@code event} on an executionListener. */
    static String attr(Element el, String local) {
        return el.getAttribute(local);
    }

    static void putAttr(Element el, String local, String value) {
        if (value == null || value.isBlank()) {
            el.removeAttribute(local);
        } else {
            el.setAttribute(local, value);
        }
    }

    static String norm(String v) {
        return v == null ? "" : v;
    }

    /** Vendor children of an element's extensionElements, e.g. all listeners of a node. */
    static List<Element> extChildren(Element owner, ActivitiDialect d, String local) {
        Element ee = ExtensionElements.find(owner);
        return ee == null ? List.of() : ExtensionElements.children(ee, d.namespaceUri(), local);
    }

    /** Direct vendor children of any parent. */
    static List<Element> kids(Element parent, ActivitiDialect d, String local) {
        return ExtensionElements.children(parent, d.namespaceUri(), local);
    }

    static Element newVendor(Element context, ActivitiDialect d, String local) {
        return VendorNamespace.createElement(context, d.namespaceUri(), d.preferredPrefix(), local);
    }

    /** Text of an element, including CDATA; empty when null. */
    static String text(Element el) {
        return el == null ? "" : el.getTextContent();
    }

    /** Replaces the text content of an element with plain or CDATA text. */
    static void setText(Element el, String value) {
        while (el.hasChildNodes()) {
            el.removeChild(el.getFirstChild());
        }
        if (value == null || value.isEmpty()) {
            return;
        }
        boolean special = value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0
                || value.indexOf('<') >= 0 || value.indexOf('>') >= 0 || value.indexOf('&') >= 0;
        el.appendChild(special && !value.contains("]]>")
                ? el.getOwnerDocument().createCDATASection(value)
                : el.getOwnerDocument().createTextNode(value));
    }

    /** Child elements of a given vendor local name, as one text value each. */
    static boolean hasKid(Element el, ActivitiDialect d, String local) {
        return !kids(el, d, local).isEmpty();
    }

    /**
     * Index from a row's hidden {@code _ref} cell into the current originals, or -1 when absent or stale.
     */
    static int refIndex(Row row, int size) {
        String ref = row.get("_ref");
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
     */
    static List<Element> rewrite(List<Element> originals, List<Row> rows,
                                 java.util.function.Supplier<Element> factory,
                                 java.util.function.BiConsumer<Element, Row> update) {
        List<Element> out = new ArrayList<>();
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (Row row : rows) {
            int idx = refIndex(row, originals.size());
            Element e = (idx >= 0 && used.add(idx)) ? originals.get(idx) : factory.get();
            update.accept(e, row);
            out.add(e);
        }
        return out;
    }

    /** Stable text key of rows (hidden cells and empty values ignored) used to detect no-op edits. */
    static String key(List<Row> rows) {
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
    static Row withRef(Map<String, String> cells, List<Row> nested, int index) {
        Map<String, String> c = new TreeMap<>(cells);
        c.put("_ref", Integer.toString(index));
        return new Row(c, nested);
    }

    static boolean isBpmn(Node n) {
        return n.getNodeType() == Node.ELEMENT_NODE && BpmnNamespaces.BPMN2.equals(n.getNamespaceURI());
    }
}
