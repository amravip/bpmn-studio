package com.bpmnstudio.runtime.activiti;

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
 * Independently installable Activiti target runtime extension (Section 6). The editor sections, validators,
 * quick fixes and built-in task types are provided by the shared Activiti/Flowable family bundle.
 */
public final class ActivitiTargetRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.activiti";
    public static final String NS_ACTIVITI = "http://activiti.org/bpmn";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "Activiti 5.x - 9.x";
    }

    @Override
    public String getEngineVersionRange() {
        return "5.x - 9.x";
    }

    @Override
    public String getDescription() {
        return "Activiti BPMN 2.0 runtime profile: service implementations and expressions, field injection, "
                + "execution and task listeners, form properties, user task assignments, call activity variable "
                + "mappings, async jobs and multi-instance settings.";
    }

    @Override
    public String getNewDiagramTargetNamespace() {
        return "http://www.activiti.org/processdef";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of(ActivitiDialect.ACTIVITI.preferredPrefix(), NS_ACTIVITI);
    }

    @Override
    public RuntimeDetectionResult detect(BpmnDocument document) {
        if (document == null) {
            return RuntimeDetectionResult.NONE;
        }
        if (document.getNamespaceDeclarations().containsValue(NS_ACTIVITI)) {
            return new RuntimeDetectionResult(95, "Found Activiti namespace: " + NS_ACTIVITI);
        }
        String exporter = document.getExporter();
        if (exporter != null && exporter.toLowerCase().contains("activiti")) {
            return new RuntimeDetectionResult(90, "Exporter matches Activiti: " + exporter);
        }
        return RuntimeDetectionResult.NONE;
    }

    @Override
    public List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        return ActivitiFamilyRuntime.propertySections(document, elementId, ActivitiDialect.ACTIVITI);
    }

    @Override
    public List<ExpressionVariable> getExpressionVariables(BpmnDocument document, String elementId) {
        return ActivitiFamilyRuntime.expressionVariables(document, elementId, ActivitiDialect.ACTIVITI);
    }

    @Override
    public List<String> getConditionLanguages() {
        return ActivitiFamilyRuntime.conditionLanguages();
    }

    @Override
    public List<ClassReference> getClassReferences(BpmnDocument document) {
        return ActivitiFamilyRuntime.classReferences(document, ActivitiDialect.ACTIVITI);
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks() {
        return ActivitiFamilyRuntime.customTasks(ActivitiDialect.ACTIVITI);
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return ActivitiFamilyRuntime.validators(ActivitiDialect.ACTIVITI);
    }

    @Override
    public List<IQuickFix> getQuickFixes(ValidationIssue issue) {
        return ActivitiFamilyRuntime.quickFixes(issue, ActivitiDialect.ACTIVITI);
    }
}
