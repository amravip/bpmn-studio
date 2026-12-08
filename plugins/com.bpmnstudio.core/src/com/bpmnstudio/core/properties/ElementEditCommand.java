package com.bpmnstudio.core.properties;

import java.util.Objects;
import java.util.function.Consumer;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Generic snapshot-based edit of one element that has an {@code id}.
 *
 * <p>The element is looked up by id on every call, so the command stays valid even when the
 * document's DOM is replaced. The first {@link #execute()} runs the mutation on the live element and
 * keeps a "before" and an "after" clone. Undo swaps the live element for a copy of "before"; redo swaps
 * in a copy of "after" without re-running the mutation, so redo is deterministic. If the edit declared
 * {@code xmlns:xsi} on definitions, undo removes it again.
 */
public final class ElementEditCommand implements ICommand {

    private final BpmnDocument document;
    private final String label;
    private final String elementId;
    private final Consumer<Element> mutation;

    private Element before;
    private Element after;
    private boolean addedXsi;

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
            boolean xsiBefore = BpmnXml.findXsiPrefix(defs) != null;
            try {
                mutation.accept(live);
            } catch (RuntimeException e) {
                live.getParentNode().replaceChild(snapshot, live);
                if (!xsiBefore) {
                    BpmnXml.removeXsiDeclaration(defs, BpmnXml.findXsiPrefix(defs));
                }
                throw e;
            }
            addedXsi = !xsiBefore && BpmnXml.findXsiPrefix(defs) != null;
            before = snapshot;
            after = (Element) live.cloneNode(true);
        } else {
            live.getParentNode().replaceChild((Element) after.cloneNode(true), live);
            if (addedXsi) {
                BpmnXml.ensureXsiPrefix(defs);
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
        if (addedXsi) {
            BpmnXml.removeXsiDeclaration(document.getDefinitionsElement(), "xsi");
        }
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
}
