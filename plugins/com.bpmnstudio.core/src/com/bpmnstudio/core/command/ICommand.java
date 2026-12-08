package com.bpmnstudio.core.command;

/**
 * Undoable semantic or diagram editing command executed via {@link CommandStack}.
 */
public interface ICommand {

    String getLabel();

    void execute();

    void undo();
}
