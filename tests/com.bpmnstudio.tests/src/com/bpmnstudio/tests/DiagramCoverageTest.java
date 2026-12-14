package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.layout.DiagramCoverage;
import com.bpmnstudio.core.layout.DiagramCoverage.Status;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * The editor offers "Generate Layout" when a process has no diagram or part of one. These tests pin the three
 * detection results and check that generating the layout turns a partial or empty diagram into a complete one.
 */
public class DiagramCoverageTest {

    /** Five diagram-relevant elements: start, task, end, and two sequence flows. No BPMNDI at all. */
    private static final String NO_DI = """
            <?xml version="1.0" encoding="UTF-8"?>
            <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL" id="defs" targetNamespace="urn:test">
              <process id="p1" isExecutable="true">
                <startEvent id="s"/>
                <task id="t"/>
                <endEvent id="e"/>
                <sequenceFlow id="f1" sourceRef="s" targetRef="t"/>
                <sequenceFlow id="f2" sourceRef="t" targetRef="e"/>
              </process>
            </definitions>
            """;

    private static final String SHAPE_TEMPLATE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                         xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                         xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                         xmlns:di="http://www.omg.org/spec/DD/20100524/DI" id="defs" targetNamespace="urn:test">
              <process id="p1" isExecutable="true">
                <startEvent id="s"/>
                <task id="t"/>
                <endEvent id="e"/>
                <sequenceFlow id="f1" sourceRef="s" targetRef="t"/>
                <sequenceFlow id="f2" sourceRef="t" targetRef="e"/>
              </process>
              <bpmndi:BPMNDiagram id="d1">
                <bpmndi:BPMNPlane id="pl1" bpmnElement="p1">
            %s
                </bpmndi:BPMNPlane>
              </bpmndi:BPMNDiagram>
            </definitions>
            """;

    private static final String START_SHAPE = """
                  <bpmndi:BPMNShape id="s_di" bpmnElement="s"><dc:Bounds x="100" y="100" width="36" height="36"/></bpmndi:BPMNShape>
            """;
    private static final String TASK_SHAPE = """
                  <bpmndi:BPMNShape id="t_di" bpmnElement="t"><dc:Bounds x="200" y="78" width="100" height="80"/></bpmndi:BPMNShape>
            """;
    private static final String END_SHAPE = """
                  <bpmndi:BPMNShape id="e_di" bpmnElement="e"><dc:Bounds x="400" y="100" width="36" height="36"/></bpmndi:BPMNShape>
            """;
    private static final String FLOW_1 = """
                  <bpmndi:BPMNEdge id="f1_di" bpmnElement="f1"><di:waypoint x="136" y="118"/><di:waypoint x="200" y="118"/></bpmndi:BPMNEdge>
            """;
    private static final String FLOW_2 = """
                  <bpmndi:BPMNEdge id="f2_di" bpmnElement="f2"><di:waypoint x="300" y="118"/><di:waypoint x="400" y="118"/></bpmndi:BPMNEdge>
            """;

    private static String withDi(String... fragments) {
        return SHAPE_TEMPLATE.formatted(String.join("", fragments));
    }

    @Test
    void processWithoutDiagramIsNone() throws Exception {
        DiagramCoverage coverage = DiagramCoverage.of(BpmnDocument.fromString(NO_DI));

        assertEquals(Status.NONE, coverage.status());
        assertEquals(5, coverage.total());
        assertEquals(5, coverage.missing());
    }

    @Test
    void fullDiagramIsComplete() throws Exception {
        String xml = withDi(START_SHAPE, TASK_SHAPE, END_SHAPE, FLOW_1, FLOW_2);

        DiagramCoverage coverage = DiagramCoverage.of(BpmnDocument.fromString(xml));

        assertEquals(Status.COMPLETE, coverage.status());
        assertEquals(0, coverage.missing());
    }

    @Test
    void partialDiagramCountsTheMissingElements() throws Exception {
        // Start and task have shapes; the end event and both flows do not.
        String xml = withDi(START_SHAPE, TASK_SHAPE);

        DiagramCoverage coverage = DiagramCoverage.of(BpmnDocument.fromString(xml));

        assertEquals(Status.PARTIAL, coverage.status());
        assertEquals(5, coverage.total());
        assertEquals(3, coverage.missing());
    }

    @Test
    void processWithNoElementsHasNothingToLayOut() throws Exception {
        String empty = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL" id="defs" targetNamespace="urn:test">
                  <process id="p1" isExecutable="true"/>
                </definitions>
                """;

        assertEquals(Status.COMPLETE, DiagramCoverage.of(BpmnDocument.fromString(empty)).status());
    }

    @Test
    void generatingTheLayoutCompletesAProcessWithoutDiagram() throws Exception {
        BpmnDocument document = BpmnDocument.fromString(NO_DI);

        assertTrue(DiagramLayoutGenerator.generateMissingDi(document) > 0);

        assertEquals(Status.COMPLETE, DiagramCoverage.of(document).status());
    }
}
