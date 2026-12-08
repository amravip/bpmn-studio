package com.bpmnstudio.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Groups several commands into one undoable step. Children run in order; undo runs in reverse.
 * If a child fails during execute, the children already applied are rolled back before the
 * exception propagates, so the document is never left half-edited.
 */
public final class CompositeCommand implements ICommand {

    private final String label;
    private final List<ICommand> children;

    public CompositeCommand(String label, List<ICommand> children) {
        this.label = Objects.requireNonNull(label, "label");
        this.children = List.copyOf(Objects.requireNonNull(children, "children"));
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public void execute() {
        List<ICommand> applied = new ArrayList<>();
        try {
            for (ICommand c : children) {
                c.execute();
                applied.add(c);
            }
        } catch (RuntimeException e) {
            for (int i = applied.size() - 1; i >= 0; i--) {
                applied.get(i).undo();
            }
            throw e;
        }
    }

    @Override
    public void undo() {
        for (int i = children.size() - 1; i >= 0; i--) {
            children.get(i).undo();
        }
    }
}
