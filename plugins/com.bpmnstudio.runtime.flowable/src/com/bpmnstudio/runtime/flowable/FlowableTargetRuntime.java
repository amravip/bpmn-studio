package com.bpmnstudio.runtime.flowable;

import java.util.List;
import java.util.Map;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.activitifamily.ActivitiDialect;
import com.bpmnstudio.runtime.activitifamily.ActivitiFamilyRuntime;
import com.bpmnstudio.runtime.api.ClassReference;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;

/**
 * Independently installable Flowable target runtime extension (Section 6). The editor sections, validators,
 * quick fixes and built-in task types are provided by the shared Activiti/Flowable family bundle.
 */
public final class FlowableTargetRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.flowable";
    public static final String NS_FLOWABLE = "http://flowable.org/bpmn";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "Flowable 6.x - 8.x";
    }

    @Override
    public String getEngineVersionRange() {
        return "6.x - 8.x";
    }

    @Override
    public String getDescription() {
        return "Flowable BPMN 2.0 runtime profile: service implementations and expressions, field injection, "
                + "execution, task and engine event listeners, form properties, HTTP and external worker tasks, "
                + "call activity mappings, async jobs and error variables.";
    }

    @Override
    public String getNewDiagramTargetNamespace() {
        return "http://www.flowable.org/processdef";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of(ActivitiDialect.FLOWABLE.preferredPrefix(), NS_FLOWABLE);
    }

    @Override
    public RuntimeDetectionResult detect(BpmnDocument document) {
        if (document == null) {
            return RuntimeDetectionResult.NONE;
        }
        if (document.getNamespaceDeclarations().containsValue(NS_FLOWABLE)) {
            return new RuntimeDetectionResult(95, "Found Flowable namespace: " + NS_FLOWABLE);
        }
        String exporter = document.getExporter();
        if (exporter != null && exporter.toLowerCase().contains("flowable")) {
            return new RuntimeDetectionResult(90, "Exporter matches Flowable: " + exporter);
        }
        return RuntimeDetectionResult.NONE;
    }

    @Override
    public List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        return ActivitiFamilyRuntime.propertySections(document, elementId, ActivitiDialect.FLOWABLE);
    }

    @Override
    public List<ExpressionVariable> getExpressionVariables(BpmnDocument document, String elementId) {
        return ActivitiFamilyRuntime.expressionVariables(document, elementId, ActivitiDialect.FLOWABLE);
    }

    @Override
    public List<String> getConditionLanguages() {
        return ActivitiFamilyRuntime.conditionLanguages();
    }

    @Override
    public List<ClassReference> getClassReferences(BpmnDocument document) {
        return ActivitiFamilyRuntime.classReferences(document, ActivitiDialect.FLOWABLE);
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks() {
        return ActivitiFamilyRuntime.customTasks(ActivitiDialect.FLOWABLE);
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return ActivitiFamilyRuntime.validators(ActivitiDialect.FLOWABLE);
    }

    @Override
    public List<IQuickFix> getQuickFixes(ValidationIssue issue) {
        return ActivitiFamilyRuntime.quickFixes(issue, ActivitiDialect.FLOWABLE);
    }
}
