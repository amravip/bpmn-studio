package com.bpmnstudio.core.model;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.bpmnstudio.core.xml.BpmnNamespaces;
import com.bpmnstudio.core.xml.DomWriter;
import com.bpmnstudio.core.xml.LossySerializationException;
import com.bpmnstudio.core.xml.SourceFormatting;
import com.bpmnstudio.core.xml.XmlPreservationMerger;
import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * Single authoritative in-memory BPMN 2.0 XML document per editor session (FR-04, ADR-003).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>Hardened XML parsing (DTD/XXE disabled, bounded size and depth).</li>
 *   <li>Byte-identical persistence when saved without edits.</li>
 *   <li>Atomic, validated serialization (never emits truncated XML).</li>
 *   <li>Preservation of unknown vendor namespaces, extensionElements, comments, CDATA, and non-process roots.</li>
 * </ul>
 */
public final class BpmnDocument {

    private byte[] originalBytes;
    private Charset charset;
    private Document dom;
    private boolean dirty;
    private String graphicalReadOnlyReason;

    private BpmnDocument(byte[] originalBytes, Charset charset, Document dom) {
        this.originalBytes = originalBytes != null ? Arrays.copyOf(originalBytes, originalBytes.length) : new byte[0];
        this.charset = charset != null ? charset : StandardCharsets.UTF_8;
        this.dom = Objects.requireNonNull(dom, "dom");
        this.dirty = false;
    }

    public static BpmnDocument load(byte[] rawBytes) throws IOException {
        try {
            Document parsed = XmlSecurity.parseSecurely(rawBytes);
            Element root = parsed.getDocumentElement();
            if (root == null || !"definitions".equals(root.getLocalName())
                    || !BpmnNamespaces.BPMN2.equals(root.getNamespaceURI())) {
                throw new IOException("Document root is not an OMG BPMN 2.0 <definitions> element.");
            }
            Charset detected = detectCharset(parsed);
            SourceFormatting.capture(parsed, rawBytes, detected);
            BpmnDocument doc = new BpmnDocument(rawBytes, detected, parsed);
            doc.inspectReadOnlyConditions();
            return doc;
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Failed to parse BPMN 2.0 XML: " + e.getMessage(), e);
        }
    }

    public static BpmnDocument fromString(String xml) throws IOException {
        return load(xml.getBytes(StandardCharsets.UTF_8));
    }

    private static Charset detectCharset(Document doc) {
        String enc = doc.getXmlEncoding();
        if (enc != null && !enc.isBlank()) {
            try {
                return Charset.forName(enc);
            } catch (Exception ignored) {
                // fallback to UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }

    private void inspectReadOnlyConditions() {
        // If document contains ONLY Choreography/Conversation with no Process or Collaboration,
        // flag graphical editing read-only (XML source & preservation remain available, FR-03/FR-04).
        boolean hasProcessOrCollab = !getElementsByBpmnLocalName("process").isEmpty()
                || !getElementsByBpmnLocalName("collaboration").isEmpty();
        boolean hasChoreographyOrConv = !getElementsByBpmnLocalName("choreography").isEmpty()
                || !getElementsByBpmnLocalName("conversation").isEmpty();
        if (!hasProcessOrCollab && hasChoreographyOrConv) {
            this.graphicalReadOnlyReason =
                    "This file contains BPMN Choreography/Conversation definitions without a Process diagram. "
                    + "Graphical editing is disabled to preserve content; use the XML Source tab to inspect or edit.";
        }
    }

    public Document getDom() {
        return dom;
    }

    public Element getDefinitionsElement() {
        return dom.getDocumentElement();
    }

    public Charset getCharset() {
        return charset;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public boolean isGraphicalReadOnly() {
        return graphicalReadOnlyReason != null;
    }

    public String getGraphicalReadOnlyReason() {
        return graphicalReadOnlyReason;
    }

    public void setGraphicalReadOnlyReason(String reason) {
        this.graphicalReadOnlyReason = reason;
    }

    /**
     * Applies an updated XML snapshot produced by the graphical renderer, merging it
     * through {@link XmlPreservationMerger} so unknown vendor metadata and extensions survive.
     */
    public void applyGraphicalXmlUpdate(String rendererXml) {
        if (isGraphicalReadOnly()) {
            throw new LossySerializationException(
                    "Graphical modification blocked in read-only mode: " + graphicalReadOnlyReason);
        }
        Document merged = XmlPreservationMerger.mergeGraphicalUpdate(this.dom, rendererXml);
        SourceFormatting.copyDocumentSource(this.dom, merged);
        this.dom = merged;
        this.dirty = true;
    }

    /**
     * Replaces the authoritative DOM from an editable XML source view after secure parse validation.
     */
    public void replaceFromSourceXml(String sourceXml) throws IOException {
        byte[] bytes = sourceXml.getBytes(charset);
        Document parsed;
        try {
            parsed = XmlSecurity.parseSecurely(bytes);
        } catch (Exception e) {
            throw new IOException("Invalid BPMN XML source: " + e.getMessage(), e);
        }
        Element root = parsed.getDocumentElement();
        if (root == null || !"definitions".equals(root.getLocalName())
                || !BpmnNamespaces.BPMN2.equals(root.getNamespaceURI())) {
            throw new IOException("Source XML root must be a BPMN 2.0 <definitions> element.");
        }
        Charset declared = detectCharset(parsed);
        if (!declared.equals(charset)) {
            // Re-encode with the encoding the source declares, otherwise the captured bytes would not match it.
            bytes = sourceXml.getBytes(declared);
            try {
                parsed = XmlSecurity.parseSecurely(bytes);
            } catch (Exception e) {
                throw new IOException("Invalid BPMN XML source: " + e.getMessage(), e);
            }
            charset = declared;
        }
        SourceFormatting.capture(parsed, bytes, charset);
        this.dom = parsed;
        this.dirty = true;
        this.graphicalReadOnlyReason = null;
        inspectReadOnlyConditions();
    }

    /**
     * Restores an earlier DOM snapshot (used by undo/redo of graphical updates and source edits).
     *
     * @param wasDirty legacy and unused: dirty state is derived from the restored bytes, because a flag
     *                 captured at execute time is wrong after a save (the saved bytes are the baseline now)
     */
    public void restoreXmlSnapshot(String xmlSnapshot, boolean wasDirty) throws IOException {
        try {
            byte[] bytes = xmlSnapshot.getBytes(charset);
            Document parsed = XmlSecurity.parseSecurely(bytes);
            SourceFormatting.capture(parsed, bytes, charset);
            this.dom = parsed;
            this.dirty = !Arrays.equals(bytes, originalBytes);
            this.graphicalReadOnlyReason = null;
            inspectReadOnlyConditions();
        } catch (Exception e) {
            throw new IOException("Failed to restore XML snapshot: " + e.getMessage(), e);
        }
    }

    /**
     * Recomputes the dirty flag after an in-place DOM change is undone: clean again only when the DOM
     * serializes back to the saved bytes, so undo never leaves the editor reporting a phantom save state.
     */
    public void refreshDirtyState() {
        try {
            this.dirty = !Arrays.equals(serializeDom(this.dom, this.charset), originalBytes);
        } catch (IOException e) {
            this.dirty = true;
        }
    }

    /**
     * Marks the current state as cleanly persisted on disk and refreshes the no-op byte baseline.
     */
    public void markSaved(byte[] persistedBytes) {
        this.originalBytes = Arrays.copyOf(persistedBytes, persistedBytes.length);
        this.dirty = false;
    }

    /**
     * Serializes the document to bytes.
     * If unmodified ({@code !isDirty()}), returns the exact original bytes (FR-04).
     * If modified, serializes atomically to an in-memory buffer and validates well-formedness before returning.
     */
    public byte[] toBytes() throws IOException {
        if (!dirty && originalBytes != null && originalBytes.length > 0) {
            return Arrays.copyOf(originalBytes, originalBytes.length);
        }
        byte[] serialized = serializeDom(this.dom, this.charset);
        // Atomic safety check: ensure serialized output is well-formed XML before caller writes to disk (NFR-04)
        try {
            XmlSecurity.parseSecurely(serialized);
        } catch (Exception e) {
            throw new IOException("Refusing to emit corrupt BPMN XML serialization: " + e.getMessage(), e);
        }
        return serialized;
    }

    public String toXmlString() throws IOException {
        return new String(toBytes(), charset);
    }

    /**
     * Serializes a DOM while keeping the source formatting captured at load time (attribute order and quotes,
     * whitespace, declaration, newline style). See {@link DomWriter}.
     */
    public static byte[] serializeDom(Document document, Charset charset) throws IOException {
        try {
            return DomWriter.toBytes(document, charset);
        } catch (Exception e) {
            throw new IOException("XML serialization failed: " + e.getMessage(), e);
        }
    }

    public Element findElementById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return findByIdRecursive(dom.getDocumentElement(), id);
    }

    private Element findByIdRecursive(Element element, String id) {
        if (id.equals(element.getAttribute("id"))) {
            return element;
        }
        Node child = element.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                Element found = findByIdRecursive((Element) child, id);
                if (found != null) {
                    return found;
                }
            }
            child = child.getNextSibling();
        }
        return null;
    }

    /**
     * BPMN 2.0 elements with the given local name, in document order. Uses one walk of the tree rather than a live
     * {@code getElementsByTagNameNS} NodeList: on the DOM implementation the OSGi test runtime uses, every
     * {@code item()} and {@code getLength()} call rescans the list, which made validation quadratic (QA-015).
     */
    public List<Element> getElementsByBpmnLocalName(String localName) {
        List<Element> results = new ArrayList<>();
        collectBpmnElements(dom.getDocumentElement(), localName, results);
        return results;
    }

    private static void collectBpmnElements(Element el, String localName, List<Element> acc) {
        if (BpmnNamespaces.BPMN2.equals(el.getNamespaceURI()) && localName.equals(el.getLocalName())) {
            acc.add(el);
        }
        Node child = el.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                collectBpmnElements((Element) child, localName, acc);
            }
            child = child.getNextSibling();
        }
    }

    public List<Element> getProcesses() {
        return getElementsByBpmnLocalName("process");
    }

    public List<Element> getAllElements() {
        List<Element> all = new ArrayList<>();
        collectElements(dom.getDocumentElement(), all);
        return all;
    }

    private void collectElements(Element el, List<Element> acc) {
        acc.add(el);
        Node child = el.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                collectElements((Element) child, acc);
            }
            child = child.getNextSibling();
        }
    }

    public Map<String, String> getNamespaceDeclarations() {
        Map<String, String> map = new LinkedHashMap<>();
        Element root = getDefinitionsElement();
        NamedNodeMap attrs = root.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr attr = (Attr) attrs.item(i);
            String name = attr.getName();
            if ("xmlns".equals(name)) {
                map.put("", attr.getValue());
            } else if (name.startsWith("xmlns:")) {
                map.put(name.substring("xmlns:".length()), attr.getValue());
            }
        }
        return map;
    }

    public String getExporter() {
        return getDefinitionsElement().getAttribute("exporter");
    }

    public String getExporterVersion() {
        return getDefinitionsElement().getAttribute("exporterVersion");
    }

    public String getTargetNamespace() {
        return getDefinitionsElement().getAttribute("targetNamespace");
    }

    public boolean hasDiagramInterchange() {
        NodeList diagrams = dom.getElementsByTagNameNS(BpmnNamespaces.BPMNDI, "BPMNDiagram");
        if (diagrams.getLength() == 0) {
            return false;
        }
        NodeList shapes = dom.getElementsByTagNameNS(BpmnNamespaces.BPMNDI, "BPMNShape");
        return shapes.getLength() > 0;
    }
}
