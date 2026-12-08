package com.bpmnstudio.runtime.api;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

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
                        "Display name of the BPMN element"),
                new PropertyDescriptor(
                        "generic.isExecutable", "Executable", "Process", null, "isExecutable", "isExecutable",
                        PropertyDescriptor.FieldType.BOOLEAN, "true", List.of("true", "false"), Set.of("process"),
                        "Marks whether the process is executable")
        );
    }
}
