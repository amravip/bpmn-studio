package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Helpers for {@code bpmn:extensionElements} and for rewriting groups of vendor children inside a parent.
 *
 * <p>Rewriting keeps the position of the group (the first original element) and every other child in
 * place. Elements passed in {@code newOrdered} are reused as they are, so unknown attributes and children of
 * a reused element survive. Originals that are not reused are removed.
 */
public final class ExtensionElements {

    private ExtensionElements() {
    }

    /** The {@code extensionElements} child of a BPMN owner, or null. */
    public static Element find(Element owner) {
        return BpmnXml.findChild(owner, "extensionElements");
    }

    /**
     * Returns the {@code extensionElements} child, creating it with the owner's BPMN prefix. The new element
     * goes right after the last {@code documentation} child, or first when there is none.
     */
    public static Element ensure(Element owner) {
        Element existing = find(owner);
        if (existing != null) {
            return existing;
        }
        Document doc = owner.getOwnerDocument();
        String prefix = owner.getPrefix();
        String qName = (prefix == null || prefix.isEmpty()) ? "extensionElements" : prefix + ":extensionElements";
        Element created = doc.createElementNS(BpmnNamespaces.BPMN2, qName);
        Element lastDoc = null;
        for (Element c : BpmnXml.bpmnChildren(owner)) {
            if ("documentation".equals(c.getLocalName())) {
                lastDoc = c;
            }
        }
        if (lastDoc != null) {
            owner.insertBefore(created, lastDoc.getNextSibling());
        } else {
            Node first = owner.getFirstChild();
            owner.insertBefore(created, first);
        }
        return created;
    }

    /** Direct children of {@code parent} in the given namespace and local name, in document order. */
    public static List<Element> children(Element parent, String nsUri, String localName) {
        List<Element> out = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE && nsUri.equals(n.getNamespaceURI())
                    && localName.equals(n.getLocalName())) {
                out.add((Element) n);
            }
        }
        return out;
    }

    /**
     * Replaces {@code oldGroup} (direct children of {@code parent}) with {@code newOrdered}. The new elements
     * take the place of the first old element, or are appended when the group was empty. Old elements that
     * are not part of {@code newOrdered} are removed; elements in {@code newOrdered} may be reused originals.
     */
    public static void replaceGroup(Element parent, List<Element> oldGroup, List<Element> newOrdered) {
        Objects.requireNonNull(parent, "parent");
        Document doc = parent.getOwnerDocument();
        Node marker = doc.createComment("");
        Node anchor = oldGroup.isEmpty() ? null : oldGroup.get(0);
        parent.insertBefore(marker, anchor);
        for (Element old : oldGroup) {
            if (old.getParentNode() == parent) {
                parent.removeChild(old);
            }
        }
        for (Element e : newOrdered) {
            if (e.getParentNode() != null) {
                e.getParentNode().removeChild(e);
            }
            parent.insertBefore(e, marker);
        }
        parent.removeChild(marker);
    }

    /**
     * Replaces a group of vendor children of an owner's extensionElements. The extensionElements is created
     * when needed and removed again when this call emptied it (and it holds nothing else).
     */
    public static void replaceVendorGroup(Element owner, List<Element> oldGroup, List<Element> newOrdered) {
        if (oldGroup.isEmpty() && newOrdered.isEmpty()) {
            return;
        }
        Element ee = ensure(owner);
        replaceGroup(ee, oldGroup, newOrdered);
        if (!oldGroup.isEmpty() && newOrdered.isEmpty() && isEmpty(ee)) {
            owner.removeChild(ee);
        }
    }

    /** True when the element has no attributes and no child other than whitespace text. */
    public static boolean isEmpty(Element e) {
        if (e.hasAttributes()) {
            return false;
        }
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() != Node.TEXT_NODE || !n.getNodeValue().isBlank()) {
                return false;
            }
        }
        return true;
    }

}
