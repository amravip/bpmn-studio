package com.bpmnstudio.core.properties;

import java.util.Objects;
import java.util.function.Consumer;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Whole-definitions snapshot edit for changes that touch many elements at once (such as a namespace
 * conversion). The mutation runs on the live definitions element. Undo and redo replace only the root
 * element with a deep copy of the stored state, so comments and processing instructions outside the root
 * are kept.
 */
public final class DocumentEditCommand implements ICommand {

    private final BpmnDocument document;
    private final String label;
    private final Consumer<Element> mutation;

    private Element before;
    private Element after;

    public DocumentEditCommand(BpmnDocument document, String label, Consumer<Element> mutation) {
        this.document = Objects.requireNonNull(document, "document");
        this.label = Objects.requireNonNull(label, "label");
        this.mutation = Objects.requireNonNull(mutation, "mutation");
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public void execute() {
        if (after == null) {
            Element live = document.getDefinitionsElement();
            Element snapshot = (Element) live.cloneNode(true);
            try {
                mutation.accept(live);
            } catch (RuntimeException e) {
                replaceRoot(snapshot);
                throw e;
            }
            before = snapshot;
            after = (Element) document.getDefinitionsElement().cloneNode(true);
        } else {
            replaceRoot((Element) after.cloneNode(true));
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        if (before == null) {
            throw new IllegalStateException("Command was never executed: " + label);
        }
        replaceRoot((Element) before.cloneNode(true));
        document.markDirty();
    }

    private void replaceRoot(Element replacement) {
        Document dom = document.getDom();
        dom.replaceChild(replacement, dom.getDocumentElement());
    }
}
