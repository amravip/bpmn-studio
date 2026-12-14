package com.bpmnstudio.runtime.api;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataSections;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.PropertySection;

/**
 * Built-in engine-independent Generic BPMN 2.0 profile (FR-07).
 */
public final class GenericBpmnRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.generic";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "Generic BPMN 2.0";
    }

    @Override
    public String getEngineVersionRange() {
        return "OMG BPMN 2.0.2";
    }

    @Override
    public String getDescription() {
        return "Engine-independent OMG BPMN 2.0.2 profile with zero-loss preservation of vendor extensions.";
    }

    /** Process variables of a plain BPMN process: {@code bpmn:property} elements with Java types. */
    @Override
    public List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        PropertySection variables = DataSections.processVariables(document, elementId,
                "generic.processVariables", "Process variables", ProcessVariables.Style.PROPERTY, null, null);
        return variables == null ? List.of() : List.of(variables);
    }

    @Override
    public Set<CapabilityLevel> getCapabilities(String bpmnElementLocalName) {
        if ("choreography".equals(bpmnElementLocalName) || "conversation".equals(bpmnElementLocalName)) {
            return EnumSet.of(CapabilityLevel.PRESERVE);
        }
        return EnumSet.of(
                CapabilityLevel.RENDER,
                CapabilityLevel.CREATE,
                CapabilityLevel.EDIT,
                CapabilityLevel.PRESERVE);
    }

    @Override
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of(
                new PropertyDescriptor(
                        "generic.name", "Name", "General", null, "name", "name",
                        PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("*"),
                        "Display name of this element, shown on the diagram and in lists. Engines and reviewers read it"
                                + " as the label of the step. Example: `Review order`."),
                new PropertyDescriptor(
                        "generic.isExecutable", "Executable", "Process", null, "isExecutable", "isExecutable",
                        PropertyDescriptor.FieldType.BOOLEAN, "true", List.of("true", "false"), Set.of("process"),
                        "Whether an engine should run this process (isExecutable). Engines skip processes that are not"
                                + " executable.")
        );
    }
}
