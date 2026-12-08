package com.bpmnstudio.runtime.activiti;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;

/**
 * Independently installable Activiti target runtime extension (Section 6).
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
        return "Activiti 7.x / 6.x";
    }

    @Override
    public String getEngineVersionRange() {
        return "6.x - 7.x";
    }

    @Override
    public String getDescription() {
        return "Activiti BPMN 2.0 runtime profile supporting activiti:* service implementations, user task assignments, and async flags.";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of("activiti", NS_ACTIVITI);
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
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of(
                new PropertyDescriptor("activiti.class", "Java Class", "Activiti Service", NS_ACTIVITI, "activiti:class", "class",
                        PropertyDescriptor.FieldType.JAVA_TYPE, "", List.of(), Set.of("serviceTask"),
                        "Activiti JavaDelegate class"),
                new PropertyDescriptor("activiti.delegateExpression", "Delegate Expression", "Activiti Service", NS_ACTIVITI, "activiti:delegateExpression", "delegateExpression",
                        PropertyDescriptor.FieldType.EXPRESSION, "", List.of(), Set.of("serviceTask"),
                        "Activiti bean delegate expression"),
                new PropertyDescriptor("activiti.expression", "Expression", "Activiti Service", NS_ACTIVITI, "activiti:expression", "expression",
                        PropertyDescriptor.FieldType.EXPRESSION, "", List.of(), Set.of("serviceTask"),
                        "Activiti expression"),
                new PropertyDescriptor("activiti.async", "Asynchronous", "Activiti Execution", NS_ACTIVITI, "activiti:async", "async",
                        PropertyDescriptor.FieldType.BOOLEAN, "false", List.of("true", "false"),
                        Set.of("serviceTask", "userTask", "scriptTask", "callActivity"),
                        "Execute asynchronously"),
                new PropertyDescriptor("activiti.assignee", "Assignee", "Activiti User Task", NS_ACTIVITI, "activiti:assignee", "assignee",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("userTask"),
                        "Assigned user"),
                new PropertyDescriptor("activiti.candidateGroups", "Candidate Groups", "Activiti User Task", NS_ACTIVITI, "activiti:candidateGroups", "candidateGroups",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("userTask"),
                        "Candidate groups")
        );
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return List.of(doc -> {
            List<ValidationIssue> issues = new ArrayList<>();
            for (Element st : doc.getElementsByBpmnLocalName("serviceTask")) {
                String id = st.getAttribute("id");
                boolean hasImpl = !st.getAttributeNS(NS_ACTIVITI, "class").isBlank()
                        || !st.getAttributeNS(NS_ACTIVITI, "delegateExpression").isBlank()
                        || !st.getAttributeNS(NS_ACTIVITI, "expression").isBlank()
                        || !st.getAttribute("implementation").isBlank();
                if (!hasImpl) {
                    issues.add(ValidationIssue.warning(
                            "activiti.serviceTask.missingImplementation",
                            ValidationCategory.RUNTIME,
                            id,
                            "Activiti Service Task '" + id + "' has no activiti:class, activiti:delegateExpression, activiti:expression, or implementation attribute."));
                }
            }
            return issues;
        });
    }
}
