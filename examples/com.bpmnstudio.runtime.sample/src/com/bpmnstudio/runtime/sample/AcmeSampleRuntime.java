package com.bpmnstudio.runtime.sample;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;

/**
 * Sample third-party BPMN 2.0 target runtime demonstrating zero-core-modification extensibility (FR-08):
 * adds custom namespace {@code acme}, custom task {@code AcmeAuditTask}, property {@code acme:auditLevel},
 * palette customization, and runtime validator.
 */
public final class AcmeSampleRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.sample.acme";
    public static final String NS_ACME = "http://example.org/acme/bpmn/1.0";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "Acme Sample Engine 1.0 (SDK Example)";
    }

    @Override
    public String getEngineVersionRange() {
        return "1.0.x";
    }

    @Override
    public String getDescription() {
        return "Reference third-party runtime demonstrating custom namespaces, tasks, properties, palette, and validation without core edits.";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of("acme", NS_ACME);
    }

    @Override
    public RuntimeDetectionResult detect(BpmnDocument document) {
        if (document != null && document.getNamespaceDeclarations().containsValue(NS_ACME)) {
            return new RuntimeDetectionResult(95, "Found Acme namespace: " + NS_ACME);
        }
        return RuntimeDetectionResult.NONE;
    }

    @Override
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of(
                new PropertyDescriptor(
                        "acme.auditLevel",
                        "Acme Audit Level",
                        "Acme Compliance",
                        NS_ACME,
                        "acme:auditLevel",
                        "auditLevel",
                        PropertyDescriptor.FieldType.ENUM,
                        "MEDIUM",
                        List.of("LOW", "MEDIUM", "HIGH"),
                        Set.of("task", "serviceTask", "userTask"),
                        "Compliance audit trail verbosity for Acme engine")
        );
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks() {
        return List.of(new CustomTaskDescriptor(
                "acme.auditTask",
                "Acme Audit Checkpoint",
                "Acme Custom Tasks",
                "serviceTask",
                Map.of("acme:audit", "true", "acme:auditLevel", "HIGH"),
                Map.of("auditPayload", "java.lang.String"),
                Map.of("auditId", "java.lang.String"),
                "Records a signed compliance audit checkpoint"));
    }

    @Override
    public List<PaletteEntryDescriptor> getPaletteEntries() {
        return List.of(new PaletteEntryDescriptor(
                "palette.acme.auditTask",
                "Acme Custom Tasks",
                "Acme Audit Checkpoint",
                "serviceTask",
                "acme.auditTask",
                Map.of("acme:audit", "true", "acme:auditLevel", "HIGH")));
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return List.of(doc -> {
            List<ValidationIssue> issues = new ArrayList<>();
            for (Element el : doc.getAllElements()) {
                if ("true".equalsIgnoreCase(el.getAttributeNS(NS_ACME, "audit"))) {
                    String level = el.getAttributeNS(NS_ACME, "auditLevel");
                    if (level == null || level.isBlank()) {
                        issues.add(ValidationIssue.error(
                                "acme.audit.missingLevel",
                                ValidationCategory.RUNTIME,
                                el.getAttribute("id"),
                                "Acme audited task '" + el.getAttribute("id") + "' requires acme:auditLevel (LOW, MEDIUM, or HIGH)."));
                    }
                }
            }
            return issues;
        });
    }
}
