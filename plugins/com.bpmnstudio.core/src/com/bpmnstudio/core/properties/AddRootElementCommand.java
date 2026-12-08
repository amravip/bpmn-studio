package com.bpmnstudio.core.properties;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.Text;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Adds a global BPMN root element (message, signal, error, escalation) directly under definitions.
 *
 * <p>Position: before the first process or collaboration, otherwise before the first BPMNDiagram,
 * otherwise appended. When the anchor is preceded by whitespace, the same whitespace is inserted
 * before the new element so the layout stays readable. Undo removes exactly what execute added.
 */
public final class AddRootElementCommand implements ICommand {

    private final BpmnDocument document;
    private final String localName;
    private final String id;
    private final String name;
    private final Map<String, String> extraAttrs;

    private Element created;
    private Text whitespace;

    public AddRootElementCommand(BpmnDocument document, String localName, String id, String name,
                                 Map<String, String> extraAttrs) {
        this.document = Objects.requireNonNull(document, "document");
        this.localName = Objects.requireNonNull(localName, "localName");
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is required");
        }
        this.id = id;
        this.name = name;
        this.extraAttrs = new LinkedHashMap<>();
        if (extraAttrs != null) {
            extraAttrs.forEach((k, v) -> {
                if (v != null && !v.isBlank()) {
                    this.extraAttrs.put(k, v);
                }
            });
        }
    }

    @Override
    public String getLabel() {
        return "Add " + localName + " " + id;
    }

    @Override
    public void execute() {
        if (document.findElementById(id) != null) {
            throw new IllegalArgumentException("Duplicate BPMN ID already exists: " + id);
        }
        Element defs = document.getDefinitionsElement();
        if (created == null) {
            created = build();
        }
        Node anchor = findAnchor(defs);
        whitespace = null;
        if (anchor != null && anchor.getPreviousSibling() instanceof Text prev && prev.getData().isBlank()) {
            whitespace = document.getDom().createTextNode(prev.getData());
            defs.insertBefore(whitespace, anchor);
        }
        defs.insertBefore(created, anchor);
        document.markDirty();
    }

    @Override
    public void undo() {
        Element defs = document.getDefinitionsElement();
        if (created != null && created.getParentNode() == defs) {
            defs.removeChild(created);
        }
        if (whitespace != null && whitespace.getParentNode() == defs) {
            defs.removeChild(whitespace);
        }
        whitespace = null;
        document.markDirty();
    }

    private Element build() {
        String prefix = document.getDefinitionsElement().getPrefix();
        String qName = (prefix == null || prefix.isEmpty()) ? localName : prefix + ":" + localName;
        Element el = document.getDom().createElementNS(BpmnNamespaces.BPMN2, qName);
        el.setAttribute("id", id);
        if (name != null && !name.isBlank()) {
            el.setAttribute("name", name);
        }
        extraAttrs.forEach(el::setAttribute);
        return el;
    }

    private static Node findAnchor(Element defs) {
        Element firstDiagram = null;
        for (Node n = defs.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element c = (Element) n;
            if (BpmnNamespaces.BPMN2.equals(c.getNamespaceURI())
                    && ("process".equals(c.getLocalName()) || "collaboration".equals(c.getLocalName()))) {
                return c;
            }
            if (firstDiagram == null && BpmnNamespaces.BPMNDI.equals(c.getNamespaceURI())
                    && "BPMNDiagram".equals(c.getLocalName())) {
                firstDiagram = c;
            }
        }
        return firstDiagram;
    }
}
