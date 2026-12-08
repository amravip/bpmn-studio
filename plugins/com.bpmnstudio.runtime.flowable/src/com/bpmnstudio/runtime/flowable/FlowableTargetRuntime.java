package com.bpmnstudio.runtime.flowable;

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
 * Independently installable Flowable target runtime extension (Section 6).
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
        return "Flowable 7.x / 6.8.x";
    }

    @Override
    public String getEngineVersionRange() {
        return "6.8.x - 7.1.x";
    }

    @Override
    public String getDescription() {
        return "Flowable BPMN 2.0 runtime profile supporting flowable:* service implementations, async flags, user assignments, and multi-instance attributes.";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of("flowable", NS_FLOWABLE);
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
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of(
                new PropertyDescriptor("flowable.class", "Java Class", "Flowable Service", NS_FLOWABLE, "flowable:class", "class",
                        PropertyDescriptor.FieldType.JAVA_TYPE, "", List.of(), Set.of("serviceTask"),
                        "Fully qualified JavaDelegate implementation class"),
                new PropertyDescriptor("flowable.delegateExpression", "Delegate Expression", "Flowable Service", NS_FLOWABLE, "flowable:delegateExpression", "delegateExpression",
                        PropertyDescriptor.FieldType.EXPRESSION, "", List.of(), Set.of("serviceTask"),
                        "Spring/CDI bean expression resolving to a JavaDelegate"),
                new PropertyDescriptor("flowable.expression", "Expression", "Flowable Service", NS_FLOWABLE, "flowable:expression", "expression",
                        PropertyDescriptor.FieldType.EXPRESSION, "", List.of(), Set.of("serviceTask"),
                        "UEL method expression"),
                new PropertyDescriptor("flowable.async", "Asynchronous", "Flowable Execution", NS_FLOWABLE, "flowable:async", "async",
                        PropertyDescriptor.FieldType.BOOLEAN, "false", List.of("true", "false"),
                        Set.of("serviceTask", "userTask", "scriptTask", "callActivity", "subProcess"),
                        "Execute activity asynchronously via Flowable Job Executor"),
                new PropertyDescriptor("flowable.assignee", "Assignee", "Flowable User Task", NS_FLOWABLE, "flowable:assignee", "assignee",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("userTask"),
                        "User ID or expression assigned to this task"),
                new PropertyDescriptor("flowable.candidateGroups", "Candidate Groups", "Flowable User Task", NS_FLOWABLE, "flowable:candidateGroups", "candidateGroups",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("userTask"),
                        "Comma-separated candidate groups"),
                new PropertyDescriptor("flowable.formKey", "Form Key", "Flowable User Task", NS_FLOWABLE, "flowable:formKey", "formKey",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("userTask", "startEvent"),
                        "Flowable form key")
        );
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return List.of(doc -> {
            List<ValidationIssue> issues = new ArrayList<>();
            for (Element st : doc.getElementsByBpmnLocalName("serviceTask")) {
                String id = st.getAttribute("id");
                boolean hasImpl = !st.getAttributeNS(NS_FLOWABLE, "class").isBlank()
                        || !st.getAttributeNS(NS_FLOWABLE, "delegateExpression").isBlank()
                        || !st.getAttributeNS(NS_FLOWABLE, "expression").isBlank()
                        || !st.getAttributeNS(NS_FLOWABLE, "type").isBlank();
                if (!hasImpl) {
                    issues.add(ValidationIssue.warning(
                            "flowable.serviceTask.missingImplementation",
                            ValidationCategory.RUNTIME,
                            id,
                            "Flowable Service Task '" + id + "' has no flowable:class, flowable:delegateExpression, flowable:expression, or flowable:type."));
                }
            }
            return issues;
        });
    }
}
