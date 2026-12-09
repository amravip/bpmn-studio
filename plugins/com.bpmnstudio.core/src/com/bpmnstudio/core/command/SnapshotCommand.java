package com.bpmnstudio.core.command;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Undoable command for a whole-document change that is easier to express as "XML before / XML after"
 * than as individual DOM edits (layout repair, XML source apply). Undo and redo restore the recorded
 * snapshots through {@link BpmnDocument#restoreXmlSnapshot}.
 */
public final class SnapshotCommand implements ICommand {

    /** The DOM mutation; may throw, in which case the document is restored to its state before the call. */
    @FunctionalInterface
    public interface Mutation {
        void apply() throws Exception;
    }

    private final String label;
    private final BpmnDocument document;
    private final Mutation mutation;
    private String before;
    private String after;

    public SnapshotCommand(String label, BpmnDocument document, Mutation mutation) {
        this.label = Objects.requireNonNull(label, "label");
        this.document = Objects.requireNonNull(document, "document");
        this.mutation = Objects.requireNonNull(mutation, "mutation");
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public void execute() {
        // CommandStack.redo() calls execute() again: replay the recorded result instead of re-running the mutation.
        if (after != null) {
            restore(after);
            return;
        }
        before = snapshot();
        try {
            mutation.apply();
        } catch (RuntimeException e) {
            restore(before);
            throw e;
        } catch (Exception e) {
            restore(before);
            throw new IllegalStateException(e.getMessage(), e);
        }
        after = snapshot();
    }

    @Override
    public void undo() {
        restore(before);
    }

    private String snapshot() {
        try {
            return document.toXmlString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void restore(String xml) {
        try {
            document.restoreXmlSnapshot(xml, false);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
