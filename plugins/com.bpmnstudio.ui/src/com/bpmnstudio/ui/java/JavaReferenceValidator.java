package com.bpmnstudio.ui.java;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IProject;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.ClassReference;
import com.bpmnstudio.runtime.api.ITargetRuntime;

/**
 * Checks the Java classes a diagram names against the project's build path: a delegate or listener that does
 * not exist, or that does not implement the engine interface, fails only at deployment or run time, so the
 * editor reports it while modelling. Engine-neutral: the active runtime lists the references.
 */
public final class JavaReferenceValidator {

    public static final String RULE_NOT_FOUND = "java.classNotFound";
    public static final String RULE_WRONG_TYPE = "java.classWrongSupertype";

    private JavaReferenceValidator() {
    }

    /** Issues for the document's class references; empty without JDT or outside a Java project. */
    public static List<ValidationIssue> check(IProject project, ITargetRuntime runtime, BpmnDocument document,
                                              JavaTypeSupport types) {
        List<ValidationIssue> out = new ArrayList<>();
        if (project == null || runtime == null || document == null || types == null
                || !types.hasJavaProject(project)) {
            return out;
        }
        List<ClassReference> refs;
        try {
            refs = runtime.getClassReferences(document);
        } catch (RuntimeException e) {
            return out; // a faulty runtime must not break validation
        }
        for (ClassReference ref : refs) {
            switch (types.check(project, ref.className(), ref.supertypes())) {
                case NOT_FOUND -> out.add(ValidationIssue.warning(RULE_NOT_FOUND, ValidationCategory.RUNTIME,
                        ref.elementId(), "The " + ref.role() + " class '" + ref.className()
                                + "' is not on the build path of project '" + project.getName() + "'."));
                case WRONG_SUPERTYPE -> out.add(ValidationIssue.warning(RULE_WRONG_TYPE,
                        ValidationCategory.RUNTIME, ref.elementId(), "The " + ref.role() + " class '"
                                + ref.className() + "' does not implement " + String.join(" or ", ref.supertypes())
                                + "."));
                default -> {
                }
            }
        }
        return out;
    }
}
