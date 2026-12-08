package com.bpmnstudio.core.command;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Undoable command wrapping a graphical update synced from the diagram renderer.
 */
public final class ApplyGraphicalSyncCommand implements ICommand {

    private final BpmnDocument document;
    private final String rendererXml;
    private String previousXml;
    private boolean previouslyDirty;

    public ApplyGraphicalSyncCommand(BpmnDocument document, String rendererXml) {
        this.document = Objects.requireNonNull(document);
        this.rendererXml = Objects.requireNonNull(rendererXml);
    }

    @Override
    public String getLabel() {
        return "Diagram Edit";
    }

    @Override
    public void execute() {
        try {
            if (previousXml == null) {
                previousXml = document.toXmlString();
                previouslyDirty = document.isDirty();
            }
            document.applyGraphicalXmlUpdate(rendererXml);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void undo() {
        if (previousXml == null) {
            return;
        }
        try {
            document.restoreXmlSnapshot(previousXml, previouslyDirty);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
