package com.bpmnstudio.core.properties;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Generic snapshot-based edit of one element that has an {@code id}.
 *
 * <p>The element is looked up by id on every call, so the command stays valid even when the
 * document's DOM is replaced. The first {@link #execute()} runs the mutation on the live element and
 * keeps a "before" and an "after" clone. Undo swaps the live element for a copy of "before"; redo swaps
 * in a copy of "after" without re-running the mutation, so redo is deterministic.
 *
 * <p>Any {@code xmlns:*} declaration the mutation adds to definitions (for example a vendor prefix used
 * for the first time, or {@code xmlns:xsi}) is removed on undo and declared again on redo. Declarations
 * that existed before the edit are never touched.
 */
public final class ElementEditCommand implements ICommand {

    private final BpmnDocument document;
    private final String label;
    private final String elementId;
    private final Consumer<Element> mutation;

    private Element before;
    private Element after;
    private final Map<String, String> addedDecls = new LinkedHashMap<>();

    public ElementEditCommand(BpmnDocument document, String label, String elementId, Consumer<Element> mutation) {
        this.document = Objects.requireNonNull(document, "document");
        this.label = Objects.requireNonNull(label, "label");
        if (elementId == null || elementId.isBlank()) {
            throw new IllegalArgumentException("elementId is required");
        }
        this.elementId = elementId;
        this.mutation = Objects.requireNonNull(mutation, "mutation");
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public void execute() {
        Element live = liveElement();
        Element defs = document.getDefinitionsElement();
        if (after == null) {
            Element snapshot = (Element) live.cloneNode(true);
            Map<String, String> declsBefore = namespaceDecls(defs);
            try {
                mutation.accept(live);
            } catch (RuntimeException e) {
                live.getParentNode().replaceChild(snapshot, live);
                removeDecls(defs, newDecls(defs, declsBefore));
                throw e;
            }
            addedDecls.clear();
            addedDecls.putAll(newDecls(defs, declsBefore));
            before = snapshot;
            after = (Element) live.cloneNode(true);
        } else {
            live.getParentNode().replaceChild((Element) after.cloneNode(true), live);
            for (Map.Entry<String, String> decl : addedDecls.entrySet()) {
                defs.setAttributeNS(BpmnNamespaces.XMLNS, decl.getKey(), decl.getValue());
            }
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        if (before == null) {
            throw new IllegalStateException("Command was never executed: " + label);
        }
        Element live = liveElement();
        live.getParentNode().replaceChild((Element) before.cloneNode(true), live);
        removeDecls(document.getDefinitionsElement(), addedDecls);
        document.markDirty();
    }

    private Element liveElement() {
        Element live = document.findElementById(elementId);
        if (live == null) {
            throw new IllegalStateException("Element not found: " + elementId);
        }
        if (live == document.getDefinitionsElement()) {
            throw new IllegalArgumentException("ElementEditCommand must not target the definitions root");
        }
        return live;
    }

    /** All {@code xmlns:prefix} declarations on the element, keyed by attribute name. */
    private static Map<String, String> namespaceDecls(Element defs) {
        Map<String, String> out = new LinkedHashMap<>();
        NamedNodeMap attrs = defs.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getName().startsWith("xmlns:")) {
                out.put(a.getName(), a.getValue());
            }
        }
        return out;
    }

    private static Map<String, String> newDecls(Element defs, Map<String, String> before) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : namespaceDecls(defs).entrySet()) {
            if (!before.containsKey(e.getKey())) {
                out.put(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    private static void removeDecls(Element defs, Map<String, String> decls) {
        for (String name : decls.keySet()) {
            defs.removeAttribute(name);
        }
    }
}
