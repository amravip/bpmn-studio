package com.bpmnstudio.runtime.activitifamily;

import java.util.List;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.runtime.api.ClassReference;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.IQuickFix;

/**
 * Entry point used by the Activiti and Flowable runtime bundles. Each runtime passes its own
 * {@link ActivitiDialect}; nothing here branches on the engine.
 */
public final class ActivitiFamilyRuntime {

    private ActivitiFamilyRuntime() {
    }

    /** Property sections for one element (empty for blank or unknown ids). Never mutates the document. */
    public static List<PropertySection> propertySections(BpmnDocument document, String elementId, ActivitiDialect d) {
        if (document == null || elementId == null || elementId.isBlank()) {
            return List.of();
        }
        return new ActivitiFamilySections(document, elementId, d).build();
    }

    /** Engine variables that expressions of the element can read (see {@link FamilyExpressions}). */
    public static List<ExpressionVariable> expressionVariables(BpmnDocument document, String elementId,
                                                               ActivitiDialect d) {
        if (document == null || elementId == null || elementId.isBlank()) {
            return List.of();
        }
        return FamilyExpressions.variables(document, elementId, d);
    }

    /** Condition languages the engine knows, for the Ctrl+Space proposals of the condition language fields. */
    public static List<String> conditionLanguages() {
        return FamilyExpressions.conditionLanguages();
    }

    /** Delegate, listener and exception classes named in the document, for build-path checks in the IDE. */
    public static List<ClassReference> classReferences(BpmnDocument document, ActivitiDialect d) {
        return document == null ? List.of() : FamilyClassReferences.collect(document, d);
    }

    public static List<IBpmnValidator> validators(ActivitiDialect d) {
        return ActivitiFamilyValidators.all(d);
    }

    public static List<IQuickFix> quickFixes(ValidationIssue issue, ActivitiDialect d) {
        if (issue == null) {
            return List.of();
        }
        if ((d.preferredPrefix() + "." + ActivitiFamilyValidators.COMPACT_LOOP_RULE).equals(issue.ruleId())) {
            return List.of(new LineBreakAfterLoopFix());
        }
        if ((d.preferredPrefix() + "." + ActivitiFamilyValidators.CONDITION_RULE).equals(issue.ruleId())) {
            return List.of(new WrapConditionFix());
        }
        if (!(d.preferredPrefix() + "." + ActivitiFamilyValidators.FOREIGN_RULE).equals(issue.ruleId())) {
            return List.of();
        }
        return List.of(new NamespaceConversionFix(d.other(), d));
    }

    /** Puts a line break (with the activity's indentation) between the loop settings and the closing tag. */
    private static final class LineBreakAfterLoopFix implements IQuickFix {
        @Override
        public String getId() {
            return "activiti.lineBreakAfterLoopCharacteristics";
        }

        @Override
        public String getLabel() {
            return "Add a line break before the closing tag";
        }

        @Override
        public String getPreviewDescription() {
            return "Inserts a line break after </multiInstanceLoopCharacteristics> so that Activiti 9 reads the"
                    + " rest of the process. The process itself does not change.";
        }

        @Override
        public com.bpmnstudio.core.command.ICommand createCommand(BpmnDocument document, ValidationIssue issue) {
            String id = issue.elementId();
            return new com.bpmnstudio.core.properties.DocumentEditCommand(document, getLabel(), defs -> {
                org.w3c.dom.Element activity = id == null ? null : document.findElementById(id);
                if (activity == null) {
                    return;
                }
                org.w3c.dom.Node last = activity.getLastChild();
                if (last instanceof org.w3c.dom.Element loop
                        && "multiInstanceLoopCharacteristics".equals(loop.getLocalName())) {
                    String indent = "";
                    if (activity.getPreviousSibling() instanceof org.w3c.dom.Text ws && ws.getData().isBlank()) {
                        indent = ws.getData().substring(ws.getData().lastIndexOf('\n') + 1);
                    }
                    activity.appendChild(activity.getOwnerDocument().createTextNode("\n" + indent));
                }
            });
        }
    }

    /** Built-in task types offered in the palette: mail and shell for both, HTTP and external worker for Flowable. */
    public static List<CustomTaskDescriptor> customTasks(ActivitiDialect d) {
        String p = d.preferredPrefix();
        String category = d.engineName() + " service tasks";
        List<CustomTaskDescriptor> out = new java.util.ArrayList<>(List.of(
                new CustomTaskDescriptor(p + ".mail", "Mail task", category, "serviceTask",
                        java.util.Map.of(p + ":type", "mail"), java.util.Map.of(), java.util.Map.of(),
                        "Sends an e-mail through the " + d.engineName() + " mail task."),
                new CustomTaskDescriptor(p + ".shell", "Shell task", category, "serviceTask",
                        java.util.Map.of(p + ":type", "shell"), java.util.Map.of(), java.util.Map.of(),
                        "Runs a shell command through the " + d.engineName() + " shell task.")));
        if (d.flowable()) {
            out.add(new CustomTaskDescriptor(p + ".http", "HTTP task", category, "serviceTask",
                    java.util.Map.of(p + ":type", "http"), java.util.Map.of(), java.util.Map.of(),
                    "Calls an HTTP endpoint through the Flowable HTTP task."));
            out.add(new CustomTaskDescriptor(p + ".externalWorker", "External worker task", category, "serviceTask",
                    java.util.Map.of(p + ":type", "external-worker"), java.util.Map.of(), java.util.Map.of(),
                    "Waits for an external worker that polls the topic."));
        }
        return List.copyOf(out);
    }
}
