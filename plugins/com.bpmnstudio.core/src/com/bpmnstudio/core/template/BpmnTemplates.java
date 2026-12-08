package com.bpmnstudio.core.template;

import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * Built-in starter templates for the New BPMN Diagram wizard (FR-01).
 */
public final class BpmnTemplates {

    public enum TemplateType {
        EMPTY_PROCESS("Empty Process"),
        SIMPLE_WORKFLOW("Simple Process (Start -> Task -> End)"),
        COLLABORATION_POOLS("Collaboration (Two Pools with Message Flow)");

        private final String displayName;

        TemplateType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private BpmnTemplates() {
    }

    /**
     * Like {@link #create(TemplateType, String, String, boolean, String)}, and also declares the given vendor
     * namespaces (prefix to URI) on {@code definitions}, so the file is recognised as belonging to a target engine
     * from the start. Prefixes and URIs must be valid; existing declarations are not duplicated.
     */
    public static String create(TemplateType type, String processId, String processName,
                                boolean executable, String targetNamespace, java.util.Map<String, String> namespaces) {
        String xml = create(type, processId, processName, executable, targetNamespace);
        if (namespaces == null || namespaces.isEmpty()) {
            return xml;
        }
        StringBuilder decls = new StringBuilder();
        for (var e : new java.util.TreeMap<>(namespaces).entrySet()) {
            String prefix = e.getKey();
            if (prefix.matches("[A-Za-z_][\\w.-]*") && !xml.contains("xmlns:" + prefix + "=")) {
                decls.append("\n                   xmlns:").append(prefix).append("=\"")
                        .append(XmlSecurity.escapeHtml(e.getValue())).append('"');
            }
        }
        String anchor = "xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\"";
        int at = xml.indexOf(anchor);
        return at < 0 ? xml : xml.substring(0, at + anchor.length()) + decls + xml.substring(at + anchor.length());
    }

    public static String create(TemplateType type, String processId, String processName,
                                boolean executable, String targetNamespace) {
        String safeId = sanitizeId(processId, "Process_1");
        String safeName = XmlSecurity.escapeHtml(processName == null || processName.isBlank() ? "New Process" : processName);
        String ns = (targetNamespace == null || targetNamespace.isBlank())
                ? "http://bpmn.io/schema/bpmn"
                : XmlSecurity.escapeHtml(targetNamespace);

        String xml = switch (type) {
            case EMPTY_PROCESS -> emptyProcess(safeId, safeName, executable, ns);
            case COLLABORATION_POOLS -> collaborationTemplate(safeId, safeName, executable, ns);
            case SIMPLE_WORKFLOW -> simpleWorkflow(safeId, safeName, executable, ns);
        };
        return xml.replace("exporterVersion=\"1.0.0\"", "exporterVersion=\"" + exporterVersion() + "\"");
    }

    /** major.minor.micro of the installed BPMN Studio core bundle; the build's version outside OSGi. */
    static String exporterVersion() {
        try {
            org.osgi.framework.Bundle bundle = org.osgi.framework.FrameworkUtil.getBundle(BpmnTemplates.class);
            if (bundle != null) {
                org.osgi.framework.Version v = bundle.getVersion();
                return v.getMajor() + "." + v.getMinor() + "." + v.getMicro();
            }
        } catch (LinkageError | RuntimeException notInOsgi) {
            // plain class path (command line validator): fall through
        }
        String impl = BpmnTemplates.class.getPackage() == null ? null
                : BpmnTemplates.class.getPackage().getImplementationVersion();
        return impl != null && !impl.isBlank() ? impl : "1.1.0";
    }

    private static String emptyProcess(String id, String name, boolean executable, String ns) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                                   xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                                   xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Definitions_%s"
                                   targetNamespace="%s"
                                   exporter="BPMN Studio for Eclipse"
                                   exporterVersion="1.0.0">
                  <bpmn2:process id="%s" name="%s" isExecutable="%s">
                    <bpmn2:startEvent id="StartEvent_1" name="Start"/>
                  </bpmn2:process>
                  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
                    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="%s">
                      <bpmndi:BPMNShape id="Shape_StartEvent_1" bpmnElement="StartEvent_1">
                        <dc:Bounds x="180" y="160" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </bpmn2:definitions>
                """.formatted(id, ns, id, name, executable, id);
    }

    private static String simpleWorkflow(String id, String name, boolean executable, String ns) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                                   xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                                   xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Definitions_%s"
                                   targetNamespace="%s"
                                   exporter="BPMN Studio for Eclipse"
                                   exporterVersion="1.0.0">
                  <bpmn2:process id="%s" name="%s" isExecutable="%s">
                    <bpmn2:startEvent id="StartEvent_1" name="Start">
                      <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                    </bpmn2:startEvent>
                    <bpmn2:task id="Task_1" name="Process Task">
                      <bpmn2:incoming>Flow_1</bpmn2:incoming>
                      <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                    </bpmn2:task>
                    <bpmn2:endEvent id="EndEvent_1" name="End">
                      <bpmn2:incoming>Flow_2</bpmn2:incoming>
                    </bpmn2:endEvent>
                    <bpmn2:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1"/>
                    <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="EndEvent_1"/>
                  </bpmn2:process>
                  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
                    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="%s">
                      <bpmndi:BPMNShape id="Shape_StartEvent_1" bpmnElement="StartEvent_1">
                        <dc:Bounds x="160" y="162" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_Task_1" bpmnElement="Task_1">
                        <dc:Bounds x="260" y="140" width="100" height="80"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_EndEvent_1" bpmnElement="EndEvent_1">
                        <dc:Bounds x="424" y="162" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNEdge id="Edge_Flow_1" bpmnElement="Flow_1">
                        <di:waypoint x="196" y="180"/>
                        <di:waypoint x="260" y="180"/>
                      </bpmndi:BPMNEdge>
                      <bpmndi:BPMNEdge id="Edge_Flow_2" bpmnElement="Flow_2">
                        <di:waypoint x="360" y="180"/>
                        <di:waypoint x="424" y="180"/>
                      </bpmndi:BPMNEdge>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </bpmn2:definitions>
                """.formatted(id, ns, id, name, executable, id);
    }

    private static String collaborationTemplate(String id, String name, boolean executable, String ns) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                                   xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                                   xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Definitions_%s"
                                   targetNamespace="%s"
                                   exporter="BPMN Studio for Eclipse"
                                   exporterVersion="1.0.0">
                  <bpmn2:collaboration id="Collaboration_1">
                    <bpmn2:participant id="Participant_1" name="%s" processRef="%s"/>
                    <bpmn2:participant id="Participant_2" name="External Partner"/>
                    <bpmn2:messageFlow id="MessageFlow_1" sourceRef="SendTask_1" targetRef="Participant_2"/>
                  </bpmn2:collaboration>
                  <bpmn2:process id="%s" name="%s" isExecutable="%s">
                    <bpmn2:startEvent id="StartEvent_1" name="Start">
                      <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                    </bpmn2:startEvent>
                    <bpmn2:sendTask id="SendTask_1" name="Send Request">
                      <bpmn2:incoming>Flow_1</bpmn2:incoming>
                      <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                    </bpmn2:sendTask>
                    <bpmn2:endEvent id="EndEvent_1" name="End">
                      <bpmn2:incoming>Flow_2</bpmn2:incoming>
                    </bpmn2:endEvent>
                    <bpmn2:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="SendTask_1"/>
                    <bpmn2:sequenceFlow id="Flow_2" sourceRef="SendTask_1" targetRef="EndEvent_1"/>
                  </bpmn2:process>
                  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
                    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="Collaboration_1">
                      <bpmndi:BPMNShape id="Shape_Participant_1" bpmnElement="Participant_1" isHorizontal="true">
                        <dc:Bounds x="120" y="80" width="520" height="180"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_StartEvent_1" bpmnElement="StartEvent_1">
                        <dc:Bounds x="180" y="152" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_SendTask_1" bpmnElement="SendTask_1">
                        <dc:Bounds x="280" y="130" width="100" height="80"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_EndEvent_1" bpmnElement="EndEvent_1">
                        <dc:Bounds x="450" y="152" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Shape_Participant_2" bpmnElement="Participant_2" isHorizontal="true">
                        <dc:Bounds x="120" y="310" width="520" height="80"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNEdge id="Edge_Flow_1" bpmnElement="Flow_1">
                        <di:waypoint x="216" y="170"/>
                        <di:waypoint x="280" y="170"/>
                      </bpmndi:BPMNEdge>
                      <bpmndi:BPMNEdge id="Edge_Flow_2" bpmnElement="Flow_2">
                        <di:waypoint x="380" y="170"/>
                        <di:waypoint x="450" y="170"/>
                      </bpmndi:BPMNEdge>
                      <bpmndi:BPMNEdge id="Edge_MessageFlow_1" bpmnElement="MessageFlow_1">
                        <di:waypoint x="330" y="210"/>
                        <di:waypoint x="330" y="310"/>
                      </bpmndi:BPMNEdge>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </bpmn2:definitions>
                """.formatted(id, ns, name, id, id, name, executable);
    }

    private static String sanitizeId(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String cleaned = raw.trim().replaceAll("[^A-Za-z0-9_\\-.]", "_");
        if (!Character.isLetter(cleaned.charAt(0)) && cleaned.charAt(0) != '_') {
            cleaned = "_" + cleaned;
        }
        return cleaned;
    }
}
