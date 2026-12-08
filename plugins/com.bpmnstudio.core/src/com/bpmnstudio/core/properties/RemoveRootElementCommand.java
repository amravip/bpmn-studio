package com.bpmnstudio.core.properties;

import java.util.Objects;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.Text;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Removes a global root element (a direct child of definitions) by id.
 *
 * <p>Undo re-inserts the same node before the sibling it had when removed, and restores a
 * whitespace text node that preceded it, so the position in the file is exact.
 */
public final class RemoveRootElementCommand implements ICommand {

    private final BpmnDocument document;
    private final String id;

    private Element removed;
    private Node nextSibling;
    private Text precedingWhitespace;

    public RemoveRootElementCommand(BpmnDocument document, String id) {
        this.document = Objects.requireNonNull(document, "document");
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is required");
        }
        this.id = id;
    }

    @Override
    public String getLabel() {
        return "Remove " + id;
    }

    @Override
    public void execute() {
        Element defs = document.getDefinitionsElement();
        Element target = removed != null ? removed : document.findElementById(id);
        if (target == null) {
            throw new IllegalStateException("Element not found: " + id);
        }
        if (target.getParentNode() != defs) {
            throw new IllegalArgumentException("Not a global definitions element: " + id);
        }
        removed = target;
        nextSibling = target.getNextSibling();
        Node prev = target.getPreviousSibling();
        precedingWhitespace = (prev instanceof Text t && t.getData().isBlank()) ? t : null;
        if (precedingWhitespace != null) {
            defs.removeChild(precedingWhitespace);
        }
        defs.removeChild(removed);
        document.markDirty();
    }

    @Override
    public void undo() {
        if (removed == null) {
            throw new IllegalStateException("Command was never executed: " + id);
        }
        Element defs = document.getDefinitionsElement();
        defs.insertBefore(removed, nextSibling);
        if (precedingWhitespace != null) {
            defs.insertBefore(precedingWhitespace, removed);
        }
        document.markDirty();
    }
}
