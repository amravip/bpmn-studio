package com.bpmnstudio.core.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Transactional undo/redo command stack supporting single and compound operations (FR-02, FR-05).
 */
public final class CommandStack {

    @FunctionalInterface
    public interface Listener {
        void onCommandStackChanged(CommandStack stack);
    }

    private final Deque<ICommand> undoStack = new ArrayDeque<>();
    private final Deque<ICommand> redoStack = new ArrayDeque<>();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public void execute(ICommand command) {
        Objects.requireNonNull(command, "command");
        command.execute();
        undoStack.push(command);
        redoStack.clear();
        fireChanged();
    }

    public void executeCompound(String label, List<ICommand> commands) {
        if (commands == null || commands.isEmpty()) {
            return;
        }
        execute(new CompoundCommand(label, commands));
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void undo() {
        if (!canUndo()) {
            return;
        }
        ICommand cmd = undoStack.pop();
        cmd.undo();
        redoStack.push(cmd);
        fireChanged();
    }

    public void redo() {
        if (!canRedo()) {
            return;
        }
        ICommand cmd = redoStack.pop();
        cmd.execute();
        undoStack.push(cmd);
        fireChanged();
    }

    /**
     * The command that the next undo reverts, or null when there is nothing to undo. Commands are compared by
     * identity, so a caller can record this at a save point and test later whether the history is back there.
     */
    public ICommand getUndoTop() {
        return undoStack.peek();
    }

    public String getUndoLabel() {
        return undoStack.isEmpty() ? null : undoStack.peek().getLabel();
    }

    public String getRedoLabel() {
        return redoStack.isEmpty() ? null : redoStack.peek().getLabel();
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
        fireChanged();
    }

    public void addListener(Listener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void fireChanged() {
        for (Listener listener : listeners) {
            listener.onCommandStackChanged(this);
        }
    }

    private static final class CompoundCommand implements ICommand {
        private final String label;
        private final List<ICommand> children;

        private CompoundCommand(String label, List<ICommand> children) {
            this.label = label;
            this.children = new ArrayList<>(children);
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public void execute() {
            for (ICommand c : children) {
                c.execute();
            }
        }

        @Override
        public void undo() {
            for (int i = children.size() - 1; i >= 0; i--) {
                children.get(i).undo();
            }
        }
    }
}
