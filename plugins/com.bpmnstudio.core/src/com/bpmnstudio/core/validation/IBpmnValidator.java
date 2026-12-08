package com.bpmnstudio.core.validation;

import java.util.List;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Validator interface implemented by core BPMN rules and optional runtime extensions.
 */
@FunctionalInterface
public interface IBpmnValidator {

    List<ValidationIssue> validate(BpmnDocument document);
}
