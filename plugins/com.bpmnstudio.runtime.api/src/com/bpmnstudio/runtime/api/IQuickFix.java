package com.bpmnstudio.runtime.api;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationIssue;

/**
 * Optional quick fix producing an undoable editor command with human-readable preview (FR-06, FR-08).
 */
public interface IQuickFix {

    String getId();

    String getLabel();

    String getPreviewDescription();

    ICommand createCommand(BpmnDocument document, ValidationIssue issue);
}
