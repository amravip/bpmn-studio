package com.bpmnstudio.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Reference-aware BPMN element ID rename command (FR-05).
 * Updates the target element's {@code id} and every internal attribute/text reference
 * pointing to the old ID (sequenceFlow sourceRef/targetRef, default, attachedToRef,
 * bpmnElement, incoming/outgoing, processRef, etc.).
 */
public final class RenameIdCommand implements ICommand {

    private static final Set<String> REFERENCE_ATTRIBUTES = Set.of(
            "sourceRef",
            "targetRef",
            "default",
            "attachedToRef",
            "processRef",
            "bpmnElement",
            "itemSubjectRef",
            "messageRef",
            "signalRef",
            "errorRef",
            "escalationRef",
            "calledElement",
            "dataObjectRef",
            "dataStoreRef",
            "activityRef"
    );

    private static final Set<String> REFERENCE_TEXT_ELEMENTS = Set.of(
            "incoming",
            "outgoing",
            "flowNodeRef",
            "sourceRef",
            "targetRef",
            "dataInputRefs",
            "optionalInputRefs",
            "whileExecutingInputRefs",
            "dataOutputRefs",
            "optionalOutputRefs",
            "whileExecutingOutputRefs",
            "inputSetRefs",
            "outputSetRefs",
            "loopDataInputRef",
            "loopDataOutputRef"
    );

    private final BpmnDocument document;
    private final String oldId;
    private final String newId;

    private final List<AttrRef> updatedAttrs = new ArrayList<>();
    private final List<Element> updatedTextNodes = new ArrayList<>();

    public RenameIdCommand(BpmnDocument document, String oldId, String newId) {
        this.document = Objects.requireNonNull(document);
        this.oldId = Objects.requireNonNull(oldId);
        this.newId = Objects.requireNonNull(newId);
    }

    @Override
    public String getLabel() {
        return "Rename ID " + oldId + " -> " + newId;
    }

    @Override
    public void execute() {
        if (newId.isBlank() || oldId.equals(newId)) {
            return;
        }
        if (document.findElementById(newId) != null) {
            throw new IllegalArgumentException("Duplicate BPMN ID already exists: " + newId);
        }
        Element target = document.findElementById(oldId);
        if (target == null) {
            throw new IllegalStateException("Element not found for rename: " + oldId);
        }

        updatedAttrs.clear();
        updatedTextNodes.clear();

        target.setAttribute("id", newId);
        for (Element el : document.getAllElements()) {
            for (String refAttr : REFERENCE_ATTRIBUTES) {
                if (el.hasAttribute(refAttr) && oldId.equals(el.getAttribute(refAttr))) {
                    el.setAttribute(refAttr, newId);
                    updatedAttrs.add(new AttrRef(el, refAttr));
                }
            }
            if (BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())
                    && REFERENCE_TEXT_ELEMENTS.contains(el.getLocalName())) {
                String text = el.getTextContent();
                if (text != null && oldId.equals(text.trim())) {
                    el.setTextContent(newId);
                    updatedTextNodes.add(el);
                }
            }
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        Element target = document.findElementById(newId);
        if (target != null) {
            target.setAttribute("id", oldId);
        }
        for (AttrRef ref : updatedAttrs) {
            ref.element.setAttribute(ref.attrName, oldId);
        }
        for (Element textEl : updatedTextNodes) {
            textEl.setTextContent(oldId);
        }
        document.refreshDirtyState();
    }

    public int getUpdatedReferenceCount() {
        return updatedAttrs.size() + updatedTextNodes.size();
    }

    private record AttrRef(Element element, String attrName) {
    }
}
