package com.bpmnstudio.core.command;

import java.util.Objects;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Undoable command for editing BPMN {@code <documentation>} child elements.
 */
public final class SetDocumentationCommand implements ICommand {

    private final BpmnDocument document;
    private final String elementId;
    private final String newText;

    private String previousText;
    private boolean existed;

    public SetDocumentationCommand(BpmnDocument document, String elementId, String newText) {
        this.document = Objects.requireNonNull(document);
        this.elementId = Objects.requireNonNull(elementId);
        this.newText = newText != null ? newText : "";
    }

    @Override
    public String getLabel() {
        return "Update documentation on " + elementId;
    }

    @Override
    public void execute() {
        Element el = document.findElementById(elementId);
        if (el == null) {
            throw new IllegalStateException("Element not found: " + elementId);
        }
        Element docEl = findDocumentation(el);
        existed = docEl != null;
        previousText = existed ? docEl.getTextContent() : null;

        if (newText.isBlank()) {
            if (docEl != null) {
                el.removeChild(docEl);
            }
        } else {
            if (docEl == null) {
                Document dom = document.getDom();
                String prefix = el.getPrefix();
                String qName = (prefix != null && !prefix.isBlank()) ? prefix + ":documentation" : "documentation";
                docEl = dom.createElementNS(BpmnNamespaces.BPMN2, qName);
                el.insertBefore(docEl, el.getFirstChild());
            }
            docEl.setTextContent(newText);
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        Element el = document.findElementById(elementId);
        if (el == null) {
            return;
        }
        Element docEl = findDocumentation(el);
        if (!existed) {
            if (docEl != null) {
                el.removeChild(docEl);
            }
        } else {
            if (docEl == null) {
                Document dom = document.getDom();
                String prefix = el.getPrefix();
                String qName = (prefix != null && !prefix.isBlank()) ? prefix + ":documentation" : "documentation";
                docEl = dom.createElementNS(BpmnNamespaces.BPMN2, qName);
                el.insertBefore(docEl, el.getFirstChild());
            }
            docEl.setTextContent(previousText != null ? previousText : "");
        }
        document.refreshDirtyState();
    }

    private static Element findDocumentation(Element parent) {
        Node c = parent.getFirstChild();
        while (c != null) {
            if (c.getNodeType() == Node.ELEMENT_NODE
                    && "documentation".equals(c.getLocalName())
                    && BpmnNamespaces.BPMN2.equals(c.getNamespaceURI())) {
                return (Element) c;
            }
            c = c.getNextSibling();
        }
        return null;
    }
}
