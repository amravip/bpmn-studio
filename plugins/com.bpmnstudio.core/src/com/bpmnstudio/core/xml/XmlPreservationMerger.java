package com.bpmnstudio.core.xml;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.w3c.dom.Attr;
import org.w3c.dom.CDATASection;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Reconciles graphical XML updates produced by an embedded renderer (such as bpmn-js)
 * against the authoritative W3C DOM so vendor namespaces, QName prefixes, extensionElements,
 * comments, CDATA wrappers, and non-process root constructs (e.g., choreography/conversation)
 * are preserved intact (FR-04, ADR-003).
 */
public final class XmlPreservationMerger {

    private static final Set<String> PROTECTED_ROOT_LOCAL_NAMES = Set.of(
            "choreography",
            "globalChoreographyTask",
            "conversation",
            "collaboration",
            "import",
            "itemDefinition",
            "interface",
            "message",
            "signal",
            "error",
            "escalation",
            "resource",
            "relationship"
    );

    private XmlPreservationMerger() {
    }

    public static Document mergeGraphicalUpdate(Document originalDoc, String updatedXml) {
        if (originalDoc == null || originalDoc.getDocumentElement() == null) {
            throw new LossySerializationException("Original BPMN document is missing a root element.");
        }
        Document updatedDoc;
        try {
            updatedDoc = XmlSecurity.parseSecurely(updatedXml.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new LossySerializationException("Renderer produced invalid or unsafe BPMN XML: " + e.getMessage(), e);
        }

        Element origRoot = originalDoc.getDocumentElement();
        Element updRoot = updatedDoc.getDocumentElement();

        if (!"definitions".equals(updRoot.getLocalName()) || !BpmnNamespaces.BPMN2.equals(updRoot.getNamespaceURI())) {
            throw new LossySerializationException("Updated XML root is not a valid BPMN 2.0 definitions element.");
        }

        // 0. Carry the source formatting (attribute order, quotes) of the original nodes over to the rebuilt ones
        SourceFormatting.copyElementSource(origRoot, updRoot);

        // 1. Preserve all namespace declarations from original root (including prefixes used only in QName values)
        Map<String, String> origNamespaces = collectNamespaceDecls(origRoot);
        for (Map.Entry<String, String> ns : origNamespaces.entrySet()) {
            if (!updRoot.hasAttribute(ns.getKey())) {
                updRoot.setAttributeNS(BpmnNamespaces.XMLNS, ns.getKey(), ns.getValue());
            }
        }

        // 2. Preserve unknown vendor attributes on root <definitions>
        preserveUnknownAttributes(origRoot, updRoot);

        // 3. Preserve top-level XML comments from original document
        preserveLeadingComments(originalDoc, updatedDoc);

        // 4. Index original elements by ID for fine-grained attribute/extension/CDATA/comment restoration
        Map<String, Element> origById = indexElementsById(origRoot);
        Map<String, Element> updById = indexElementsById(updRoot);

        for (Map.Entry<String, Element> entry : updById.entrySet()) {
            Element origEl = origById.get(entry.getKey());
            if (origEl != null) {
                Element updEl = entry.getValue();
                SourceFormatting.copyElementSource(origEl, updEl);
                preserveUnknownAttributes(origEl, updEl);
                preserveIdlessChildAttributes(origEl, updEl);
                preserveExtensionElements(origEl, updEl, updatedDoc);
                preserveCdataWrappers(origEl, updEl, updatedDoc);
                preserveChildComments(origEl, updEl, updatedDoc);
            }
        }

        // 5. Preserve non-process root elements (choreography, conversation, custom vendor root nodes, etc.)
        //    that the renderer dropped or does not model graphically.
        preserveMissingProtectedRootElements(origRoot, updRoot, updatedDoc);

        // 6. Verify no custom namespace declaration was silently lost
        Map<String, String> finalNamespaces = collectNamespaceDecls(updRoot);
        for (Map.Entry<String, String> origNs : origNamespaces.entrySet()) {
            if (!finalNamespaces.containsValue(origNs.getValue())) {
                throw new LossySerializationException(
                        "Preservation guard blocked save: namespace URI would be lost: " + origNs.getValue());
            }
        }

        return updatedDoc;
    }

    private static Map<String, String> collectNamespaceDecls(Element root) {
        Map<String, String> result = new LinkedHashMap<>();
        NamedNodeMap attrs = root.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr attr = (Attr) attrs.item(i);
            String name = attr.getName();
            if ("xmlns".equals(name) || name.startsWith("xmlns:")) {
                result.put(name, attr.getValue());
            }
        }
        return result;
    }

    private static Map<String, Element> indexElementsById(Element root) {
        Map<String, Element> map = new HashMap<>();
        indexRecursive(root, map);
        return map;
    }

    private static void indexRecursive(Element element, Map<String, Element> map) {
        String id = element.getAttribute("id");
        if (id != null && !id.isBlank()) {
            map.putIfAbsent(id, element);
        }
        Node child = element.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                indexRecursive((Element) child, map);
            }
            child = child.getNextSibling();
        }
    }

    private static void preserveUnknownAttributes(Element origEl, Element updEl) {
        NamedNodeMap origAttrs = origEl.getAttributes();
        for (int i = 0; i < origAttrs.getLength(); i++) {
            Attr attr = (Attr) origAttrs.item(i);
            String name = attr.getName();
            if ("xmlns".equals(name) || name.startsWith("xmlns:")) {
                continue;
            }
            String nsUri = attr.getNamespaceURI();
            if (!BpmnNamespaces.isStandardBpmnNamespace(nsUri)) {
                String localName = attr.getLocalName() != null ? attr.getLocalName() : name;
                boolean present = nsUri != null
                        ? updEl.hasAttributeNS(nsUri, localName)
                        : updEl.hasAttribute(name);
                if (!present) {
                    if (nsUri != null) {
                        updEl.setAttributeNS(nsUri, attr.getName(), attr.getValue());
                    } else {
                        updEl.setAttribute(name, attr.getValue());
                    }
                }
            }
        }
    }

    private static void preserveExtensionElements(Element origEl, Element updEl, Document updDoc) {
        Element origExt = findDirectChildByLocalName(origEl, BpmnNamespaces.BPMN2, "extensionElements");
        if (origExt == null) {
            return;
        }
        Element updExt = findDirectChildByLocalName(updEl, BpmnNamespaces.BPMN2, "extensionElements");
        if (updExt == null) {
            Node imported = updDoc.importNode(origExt, true);
            updEl.insertBefore(imported, updEl.getFirstChild());
            return;
        }

        // Multiset matching: two same-tag children without id/name (e.g. two executionListeners) must both survive,
        // so each updated child consumes at most one original occurrence.
        Map<String, Integer> remaining = new HashMap<>();
        for (Element updChildEl : childElements(updExt)) {
            remaining.merge(extensionChildKey(updChildEl), 1, Integer::sum);
        }
        for (Element origChildEl : childElements(origExt)) {
            String key = extensionChildKey(origChildEl);
            int count = remaining.getOrDefault(key, 0);
            if (count > 0) {
                remaining.put(key, count - 1);
            } else {
                updExt.appendChild(updDoc.importNode(origChildEl, true));
            }
        }
    }

    private static String extensionChildKey(Element el) {
        String ns = el.getNamespaceURI() != null ? el.getNamespaceURI() : "";
        String local = el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
        String nameAttr = el.getAttribute("name");
        String idAttr = el.getAttribute("id");
        if (!idAttr.isBlank() || !nameAttr.isBlank()) {
            return ns + "|" + local + "|" + idAttr + "|" + nameAttr;
        }
        // Without id or name, fall back to a fingerprint of the attributes and text (namespace declarations excluded).
        List<String> attrs = new ArrayList<>();
        NamedNodeMap attributes = el.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Attr attr = (Attr) attributes.item(i);
            String name = attr.getName();
            if (!"xmlns".equals(name) && !name.startsWith("xmlns:")) {
                attrs.add(name + "=" + attr.getValue());
            }
        }
        Collections.sort(attrs);
        return ns + "|" + local + "|" + String.join(",", attrs) + "|" + el.getTextContent().trim();
    }

    /**
     * Restores vendor attributes on id-less descendants (e.g. multiInstanceLoopCharacteristics), which the
     * id index cannot reach. Children are paired by (namespace, localName, ordinal among same-named siblings).
     * Children with their own id are handled by the id map, and extensionElements separately.
     */
    private static void preserveIdlessChildAttributes(Element origEl, Element updEl) {
        List<Element> updChildren = childElements(updEl);
        Map<String, Integer> seen = new HashMap<>();
        for (Element origChild : childElements(origEl)) {
            String ns = origChild.getNamespaceURI();
            String local = origChild.getLocalName() != null ? origChild.getLocalName() : origChild.getNodeName();
            int ordinal = seen.merge(ns + "|" + local, 1, Integer::sum) - 1;
            if (!origChild.getAttribute("id").isBlank() || "extensionElements".equals(local)) {
                continue;
            }
            Element updChild = nthChildNamed(updChildren, ns, local, ordinal);
            if (updChild != null) {
                preserveUnknownAttributes(origChild, updChild);
                preserveIdlessChildAttributes(origChild, updChild);
            }
        }
    }

    private static Element nthChildNamed(List<Element> children, String ns, String local, int ordinal) {
        int seen = 0;
        for (Element child : children) {
            String childLocal = child.getLocalName() != null ? child.getLocalName() : child.getNodeName();
            if (Objects.equals(ns, child.getNamespaceURI()) && local.equals(childLocal)) {
                if (seen == ordinal) {
                    return child;
                }
                seen++;
            }
        }
        return null;
    }

    private static List<Element> childElements(Element parent) {
        List<Element> result = new ArrayList<>();
        Node child = parent.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                result.add((Element) child);
            }
            child = child.getNextSibling();
        }
        return result;
    }

    private static void preserveCdataWrappers(Element origEl, Element updEl, Document updDoc) {
        restoreSingleElementCdata(origEl, updEl, updDoc);

        // Also restore CDATA wrappers on child elements without their own IDs
        // (such as <conditionExpression>, <script>, <documentation>).
        Node origChild = origEl.getFirstChild();
        while (origChild != null) {
            if (origChild instanceof Element origChildEl && origChildEl.getAttribute("id").isBlank()) {
                String ns = origChildEl.getNamespaceURI();
                String local = origChildEl.getLocalName() != null ? origChildEl.getLocalName() : origChildEl.getNodeName();
                Element updChildEl = findDirectChildByLocalName(updEl, ns, local);
                if (updChildEl != null) {
                    restoreSingleElementCdata(origChildEl, updChildEl, updDoc);
                }
            }
            origChild = origChild.getNextSibling();
        }
    }

    private static void restoreSingleElementCdata(Element origEl, Element updEl, Document updDoc) {
        String origCdata = extractSingleCdata(origEl);
        if (origCdata == null) {
            return;
        }
        if (extractSingleCdata(updEl) != null) {
            return;
        }
        String updText = updEl.getTextContent();
        if (updText != null && updText.trim().equals(origCdata.trim())) {
            while (updEl.hasChildNodes()) {
                updEl.removeChild(updEl.getFirstChild());
            }
            CDATASection cdata = updDoc.createCDATASection(origCdata);
            updEl.appendChild(cdata);
        }
    }

    private static String extractSingleCdata(Element el) {
        Node child = el.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.CDATA_SECTION_NODE) {
                return child.getNodeValue();
            }
            child = child.getNextSibling();
        }
        return null;
    }

    private static void preserveChildComments(Element origEl, Element updEl, Document updDoc) {
        List<String> existingComments = new ArrayList<>();
        Node uc = updEl.getFirstChild();
        while (uc != null) {
            if (uc.getNodeType() == Node.COMMENT_NODE) {
                existingComments.add(uc.getNodeValue());
            }
            uc = uc.getNextSibling();
        }
        Node oc = origEl.getFirstChild();
        while (oc != null) {
            if (oc.getNodeType() == Node.COMMENT_NODE) {
                String text = oc.getNodeValue();
                if (!existingComments.contains(text)) {
                    Comment imported = updDoc.createComment(text);
                    updEl.insertBefore(imported, updEl.getFirstChild());
                    existingComments.add(text);
                }
            }
            oc = oc.getNextSibling();
        }
    }

    private static void preserveLeadingComments(Document origDoc, Document updDoc) {
        Set<String> existing = new HashSet<>();
        NodeList updNodes = updDoc.getChildNodes();
        for (int i = 0; i < updNodes.getLength(); i++) {
            if (updNodes.item(i).getNodeType() == Node.COMMENT_NODE) {
                existing.add(updNodes.item(i).getNodeValue());
            }
        }
        NodeList origNodes = origDoc.getChildNodes();
        Element updRoot = updDoc.getDocumentElement();
        for (int i = 0; i < origNodes.getLength(); i++) {
            Node n = origNodes.item(i);
            if (n.getNodeType() == Node.COMMENT_NODE && !existing.contains(n.getNodeValue())) {
                updDoc.insertBefore(updDoc.createComment(n.getNodeValue()), updRoot);
                existing.add(n.getNodeValue());
            }
        }
    }

    private static void preserveMissingProtectedRootElements(Element origRoot, Element updRoot, Document updDoc) {
        Set<String> updRootKeys = new HashSet<>();
        Node uc = updRoot.getFirstChild();
        while (uc != null) {
            if (uc.getNodeType() == Node.ELEMENT_NODE) {
                updRootKeys.add(rootChildKey((Element) uc));
            }
            uc = uc.getNextSibling();
        }

        // Find BPMNDiagram insertion anchor so semantic root elements stay before BPMNDI
        Element firstDiagram = findDirectChildByLocalName(updRoot, BpmnNamespaces.BPMNDI, "BPMNDiagram");

        Node oc = origRoot.getFirstChild();
        while (oc != null) {
            if (oc.getNodeType() == Node.ELEMENT_NODE) {
                Element origChild = (Element) oc;
                String ns = origChild.getNamespaceURI();
                String local = origChild.getLocalName() != null ? origChild.getLocalName() : origChild.getNodeName();
                boolean isNonStandard = !BpmnNamespaces.isStandardBpmnNamespace(ns);
                boolean isProtectedBpmn = BpmnNamespaces.BPMN2.equals(ns) && PROTECTED_ROOT_LOCAL_NAMES.contains(local);

                if ((isNonStandard || isProtectedBpmn) && !updRootKeys.contains(rootChildKey(origChild))) {
                    Node imported = updDoc.importNode(origChild, true);
                    if (firstDiagram != null) {
                        updRoot.insertBefore(imported, firstDiagram);
                    } else {
                        updRoot.appendChild(imported);
                    }
                    updRootKeys.add(rootChildKey(origChild));
                }
            }
            oc = oc.getNextSibling();
        }
    }

    private static String rootChildKey(Element el) {
        String ns = el.getNamespaceURI() != null ? el.getNamespaceURI() : "";
        String local = el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
        String id = el.getAttribute("id");
        if (id != null && !id.isBlank()) {
            return ns + "|" + local + "|id:" + id;
        }
        String location = el.getAttribute("location");
        String namespace = el.getAttribute("namespace");
        return ns + "|" + local + "|" + namespace + "|" + location;
    }

    private static Element findDirectChildByLocalName(Element parent, String nsUri, String localName) {
        Node child = parent.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                Element el = (Element) child;
                if (localName.equals(el.getLocalName())
                        && (nsUri == null || nsUri.equals(el.getNamespaceURI()))) {
                    return el;
                }
            }
            child = child.getNextSibling();
        }
        return null;
    }
}
