package com.bpmnstudio.runtime.activitifamily;

import java.util.List;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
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

    /** Delegate, listener and exception classes named in the document, for build-path checks in the IDE. */
    public static List<ClassReference> classReferences(BpmnDocument document, ActivitiDialect d) {
        return document == null ? List.of() : FamilyClassReferences.collect(document, d);
    }

    public static List<IBpmnValidator> validators(ActivitiDialect d) {
        return ActivitiFamilyValidators.all(d);
    }

    public static List<IQuickFix> quickFixes(ValidationIssue issue, ActivitiDialect d) {
        if (issue == null || !(d.preferredPrefix() + "." + ActivitiFamilyValidators.FOREIGN_RULE).equals(issue.ruleId())) {
            return List.of();
        }
        return List.of(new NamespaceConversionFix(d.other(), d));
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
