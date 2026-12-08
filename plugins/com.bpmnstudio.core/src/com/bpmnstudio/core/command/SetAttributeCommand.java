package com.bpmnstudio.core.command;

import java.util.Objects;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Undoable namespace-aware attribute modification command.
 */
public final class SetAttributeCommand implements ICommand {

    private final BpmnDocument document;
    private final String elementId;
    private final String namespaceUri;
    private final String qualifiedName;
    private final String localName;
    private final String newValue;

    private boolean hadPrevious;
    private String previousValue;
    private boolean wasDirty;

    public SetAttributeCommand(BpmnDocument document, String elementId, String attributeName, String newValue) {
        this(document, elementId, null, attributeName, attributeName, newValue);
    }

    public SetAttributeCommand(BpmnDocument document, String elementId, String namespaceUri,
                               String qualifiedName, String localName, String newValue) {
        this.document = Objects.requireNonNull(document);
        this.elementId = Objects.requireNonNull(elementId);
        this.namespaceUri = namespaceUri;
        this.qualifiedName = Objects.requireNonNull(qualifiedName);
        this.localName = Objects.requireNonNull(localName);
        this.newValue = newValue;
    }

    @Override
    public String getLabel() {
        return "Set " + qualifiedName + " on " + elementId;
    }

    @Override
    public void execute() {
        Element el = document.findElementById(elementId);
        if (el == null) {
            throw new IllegalStateException("Element not found: " + elementId);
        }
        wasDirty = document.isDirty();
        if (namespaceUri != null && !namespaceUri.isBlank()) {
            ensureNamespaceDeclared(document.getDefinitionsElement(), qualifiedName, namespaceUri);
            hadPrevious = el.hasAttributeNS(namespaceUri, localName);
            previousValue = hadPrevious ? el.getAttributeNS(namespaceUri, localName) : null;
            if (newValue == null) {
                el.removeAttributeNS(namespaceUri, localName);
            } else {
                el.setAttributeNS(namespaceUri, qualifiedName, newValue);
            }
        } else {
            hadPrevious = el.hasAttribute(qualifiedName);
            previousValue = hadPrevious ? el.getAttribute(qualifiedName) : null;
            if (newValue == null) {
                el.removeAttribute(qualifiedName);
            } else {
                el.setAttribute(qualifiedName, newValue);
            }
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        Element el = document.findElementById(elementId);
        if (el == null) {
            return;
        }
        if (namespaceUri != null && !namespaceUri.isBlank()) {
            if (hadPrevious) {
                el.setAttributeNS(namespaceUri, qualifiedName, previousValue);
            } else {
                el.removeAttributeNS(namespaceUri, localName);
            }
        } else {
            if (hadPrevious) {
                el.setAttribute(qualifiedName, previousValue);
            } else {
                el.removeAttribute(qualifiedName);
            }
        }
        if (!wasDirty) {
            // Note: keeping dirty flag conservative if prior state cannot guarantee byte identity
        }
    }

    private static void ensureNamespaceDeclared(Element root, String qName, String nsUri) {
        int colon = qName.indexOf(':');
        if (colon > 0) {
            String prefix = qName.substring(0, colon);
            String xmlnsAttr = "xmlns:" + prefix;
            if (!root.hasAttribute(xmlnsAttr)) {
                root.setAttributeNS(BpmnNamespaces.XMLNS, xmlnsAttr, nsUri);
            }
        }
    }
}
