package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Root {@code itemDefinition} elements that carry a Java or XSD type through {@code itemSubjectRef}.
 *
 * <p>Must run inside an undoable command that snapshots the definitions element (see
 * {@link DocumentEditCommand}), because item definitions are root elements.
 */
public final class ItemDefinitions {

    private static final String ITEM = "itemDefinition";

    private ItemDefinitions() {
    }

    /** Structure (Java or XSD type) of the item definition with the given id, or "" when unknown. */
    public static String structureOf(BpmnDocument doc, String itemRef) {
        if (itemRef == null || itemRef.isBlank()) {
            return "";
        }
        Element item = doc.findElementById(itemRef);
        if (item == null || !ITEM.equals(item.getLocalName())) {
            return "";
        }
        return item.getAttribute("structureRef");
    }

    /**
     * Returns the id of an item definition whose structure is {@code structureRef}. Starts at {@code baseId}
     * and adds {@code _2}, {@code _3}, ... so an existing item of another type is never overwritten. Creates the
     * root element when missing.
     */
    public static String ensure(BpmnDocument doc, String baseId, String structureRef) {
        Objects.requireNonNull(structureRef, "structureRef");
        Element defs = doc.getDefinitionsElement();
        for (int i = 1; ; i++) {
            String candidate = i == 1 ? baseId : baseId + "_" + i;
            Element existing = doc.findElementById(candidate);
            if (existing == null) {
                Element created = defs.getOwnerDocument().createElementNS(BpmnNamespaces.BPMN2,
                        qualify(defs, ITEM));
                created.setAttribute("id", candidate);
                created.setAttribute("structureRef", structureRef);
                BpmnXml.insertFormatted(defs, created, anchor(defs));
                return candidate;
            }
            if (ITEM.equals(existing.getLocalName()) && structureRef.equals(existing.getAttribute("structureRef"))) {
                return candidate;
            }
        }
    }

    /**
     * Removes each listed item definition that is no longer referenced by any element. Ids that do not name an
     * item definition are ignored.
     */
    public static void pruneUnreferenced(BpmnDocument doc, Collection<String> ids) {
        Element defs = doc.getDefinitionsElement();
        for (String id : new ArrayList<>(ids)) {
            if (id == null || id.isBlank()) {
                continue;
            }
            Element item = doc.findElementById(id);
            if (item != null && ITEM.equals(item.getLocalName()) && item.getParentNode() == defs
                    && RootElements.referencedBy(doc, id).isEmpty()) {
                BpmnXml.removeFormatted(defs, item);
            }
        }
    }

    /** Id-safe form of a name: letters, digits and underscores only, never empty. */
    public static String safeId(String name) {
        String s = name == null ? "" : name.replaceAll("[^A-Za-z0-9_]", "_");
        return s.isEmpty() ? "_" : s;
    }

    private static String qualify(Element defs, String local) {
        String prefix = defs.getPrefix();
        return (prefix == null || prefix.isEmpty()) ? local : prefix + ":" + local;
    }

    /** Before the first process or collaboration, else before the first BPMNDiagram, else at the end. */
    private static Node anchor(Element defs) {
        Node diagram = null;
        for (Node n = defs.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && BpmnNamespaces.BPMN2.equals(e.getNamespaceURI())
                    && ("process".equals(e.getLocalName()) || "collaboration".equals(e.getLocalName()))) {
                return e;
            }
            if (n instanceof Element e && "BPMNDiagram".equals(e.getLocalName()) && diagram == null) {
                diagram = e;
            }
        }
        return diagram;
    }
}
