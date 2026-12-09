package com.bpmnstudio.tests.qa;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.bpmnstudio.core.command.ApplyGraphicalSyncCommand;
import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.CompositeCommand;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Independent QA Suite — Section 7: Critical XML Round-Trip, Preservation,
 * Command Stack Integrity, and Multi-Cycle Stability.
 */
public class QaRoundTripAndIntegrityTest {

    private static final String BPMN2_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final String FLOWABLE_NS = "http://flowable.org/bpmn";
    private static final String ACTIVITI_NS = "http://activiti.org/bpmn";
    private static final String DROOLS_NS = "http://www.jboss.org/drools";
    private static final String VENDOR_NS = "http://vendor.qa.example/ns/2.0";
    private static final String QNAME_NS = "http://types.qa.example/schema";

    private static final String RICH_MULTI_VENDOR_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!-- QA Header Comment: preserve across all cycles -->
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                               xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                               xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:drools="http://www.jboss.org/drools"
                               xmlns:flowable="http://flowable.org/bpmn"
                               xmlns:vnd="http://vendor.qa.example/ns/2.0"
                               xmlns:qtype="http://types.qa.example/schema"
                               id="Def_QA_Rich"
                               targetNamespace="http://vendor.qa.example/bpmn"
                               vnd:schemaRevision="42">
              <bpmn2:itemDefinition id="Item_Order" structureRef="qtype:PurchaseOrder"/>
              <bpmn2:message id="Msg_Order" name="Order Received — 日本語 / Übung" itemRef="Item_Order"/>
              <bpmn2:process id="Proc_QA" name="QA Order Process (日本語)" isExecutable="true" drools:packageName="com.qa.orders">
                <!-- Inner process comment -->
                <bpmn2:startEvent id="Start_QA" name="Start">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:serviceTask id="Svc_QA" name="Process Order" flowable:class="com.qa.OrderDelegate" vnd:slaSeconds="30">
                  <bpmn2:extensionElements>
                    <vnd:policy id="pol_1" level="strict">
                      <vnd:rule>no-drop</vnd:rule>
                    </vnd:policy>
                    <flowable:executionListener event="start" class="com.qa.StartListener"/>
                    <flowable:executionListener event="end" class="com.qa.EndListener"/>
                  </bpmn2:extensionElements>
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                </bpmn2:serviceTask>
                <bpmn2:endEvent id="End_QA" name="End">
                  <bpmn2:incoming>Flow_2</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_QA" targetRef="Svc_QA">
                  <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression"><![CDATA[total >= 100 && currency != "XXX"]]></bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Svc_QA" targetRef="End_QA"/>
              </bpmn2:process>
              <bpmndi:BPMNDiagram id="Diag_QA">
                <bpmndi:BPMNPlane id="Plane_QA" bpmnElement="Proc_QA">
                  <bpmndi:BPMNShape id="Shape_Start_QA" bpmnElement="Start_QA">
                    <dc:Bounds x="100" y="100" width="36" height="36"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNShape id="Shape_Svc_QA" bpmnElement="Svc_QA">
                    <dc:Bounds x="200" y="78" width="100" height="80"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNShape id="Shape_End_QA" bpmnElement="End_QA">
                    <dc:Bounds x="360" y="100" width="36" height="36"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNEdge id="Edge_Flow_1" bpmnElement="Flow_1">
                    <di:waypoint x="136" y="118"/>
                    <di:waypoint x="200" y="118"/>
                  </bpmndi:BPMNEdge>
                  <bpmndi:BPMNEdge id="Edge_Flow_2" bpmnElement="Flow_2">
                    <di:waypoint x="300" y="118"/>
                    <di:waypoint x="360" y="118"/>
                  </bpmndi:BPMNEdge>
                </bpmndi:BPMNPlane>
              </bpmndi:BPMNDiagram>
            </bpmn2:definitions>
            """;

    private static String sha256(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static Document independentParse(byte[] bytes) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }

    @Test
    void noOpSavePreservesExactBytesAcrossEncodingsBomAndLineEndings() throws Exception {
        // 1. UTF-8 with BOM + CRLF
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = RICH_MULTI_VENDOR_FIXTURE.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] utf8BomCrlf = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, utf8BomCrlf, 0, bom.length);
        System.arraycopy(body, 0, utf8BomCrlf, bom.length, body.length);

        BpmnDocument docBom = BpmnDocument.load(utf8BomCrlf);
        assertFalse(docBom.isDirty());
        assertEquals(sha256(utf8BomCrlf), sha256(docBom.toBytes()),
                "UTF-8 BOM + CRLF file must save byte-identically when unmodified");

        // 2. ISO-8859-1 encoding
        String isoXml = """
                <?xml version="1.0" encoding="ISO-8859-1"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_ISO" targetNamespace="http://qa.example/iso">
                  <bpmn2:process id="P_ISO" name="Überprüfung café" isExecutable="true"/>
                </bpmn2:definitions>
                """;
        byte[] isoBytes = isoXml.getBytes(StandardCharsets.ISO_8859_1);
        BpmnDocument docIso = BpmnDocument.load(isoBytes);
        assertEquals(StandardCharsets.ISO_8859_1, docIso.getCharset());
        assertArrayEquals(isoBytes, docIso.toBytes(), "ISO-8859-1 no-op save must be byte-identical");
    }

    @Test
    void fiveEditSaveReopenCyclesCauseNoProgressiveLossOrGeometryDrift() throws Exception {
        byte[] current = RICH_MULTI_VENDOR_FIXTURE.getBytes(StandardCharsets.UTF_8);
        for (int cycle = 1; cycle <= 5; cycle++) {
            BpmnDocument doc = BpmnDocument.load(current);
            CommandStack stack = new CommandStack();
            stack.execute(new SetAttributeCommand(doc, "Svc_QA", "name", "Process Order v" + cycle));
            current = doc.toBytes();
            doc.markSaved(current);

            Document parsed = independentParse(current);
            NodeList svcList = parsed.getElementsByTagNameNS(BPMN2_NS, "serviceTask");
            assertEquals(1, svcList.getLength(), "Cycle " + cycle + ": single serviceTask");
            Element svc = (Element) svcList.item(0);
            assertEquals("Process Order v" + cycle, svc.getAttribute("name"));
            assertEquals("com.qa.OrderDelegate", svc.getAttributeNS(FLOWABLE_NS, "class"));
            assertEquals("30", svc.getAttributeNS(VENDOR_NS, "slaSeconds"));

            // Verify listeners were not duplicated or lost across cycles
            assertEquals(2, parsed.getElementsByTagNameNS(FLOWABLE_NS, "executionListener").getLength(),
                    "Cycle " + cycle + ": executionListener count must stay 2");
            assertEquals(1, parsed.getElementsByTagNameNS(VENDOR_NS, "policy").getLength(),
                    "Cycle " + cycle + ": unknown vendor extension must not duplicate or vanish");

            // Verify BPMNDI coordinates remained completely untouched
            Element shapeSvc = null;
            NodeList shapes = parsed.getElementsByTagNameNS("http://www.omg.org/spec/BPMN/20100524/DI", "BPMNShape");
            for (int i = 0; i < shapes.getLength(); i++) {
                Element s = (Element) shapes.item(i);
                if ("Svc_QA".equals(s.getAttribute("bpmnElement"))) {
                    shapeSvc = s;
                }
            }
            assertNotNull(shapeSvc);
            Element bounds = (Element) shapeSvc.getElementsByTagNameNS("http://www.omg.org/spec/DD/20100524/DC", "Bounds").item(0);
            assertEquals("200", bounds.getAttribute("x"), "Cycle " + cycle + ": x coordinate must not drift");
            assertEquals("78", bounds.getAttribute("y"), "Cycle " + cycle + ": y coordinate must not drift");

            // Verify CDATA, QName namespace, comments, and Unicode survived
            String xmlStr = new String(current, StandardCharsets.UTF_8);
            assertTrue(xmlStr.contains("<![CDATA[total >= 100 && currency != \"XXX\"]]>"), "Cycle " + cycle + ": CDATA lost");
            assertTrue(xmlStr.contains("QA Header Comment"), "Cycle " + cycle + ": header comment lost");
            assertTrue(xmlStr.contains("Inner process comment"), "Cycle " + cycle + ": inner comment lost");
            assertTrue(xmlStr.contains("日本語"), "Cycle " + cycle + ": Unicode lost");
            assertTrue(xmlStr.contains(QNAME_NS), "Cycle " + cycle + ": QName namespace lost");
        }
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-001 (Critical):
     * Undo after Save on a graphical edit (ApplyGraphicalSyncCommand) must mark the document
     * dirty and serialize the UNDONE DOM rather than silently returning the saved bytes!
     */
    @Test
    void qa001_undoAfterSaveOnGraphicalEditMustSerializeUndoneState() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        CommandStack stack = new CommandStack();

        String renamedRendererXml = RICH_MULTI_VENDOR_FIXTURE.replace(
                "name=\"Process Order\"", "name=\"Edited On Canvas\"");

        // 1. Graphical edit
        stack.execute(new ApplyGraphicalSyncCommand(doc, renamedRendererXml));
        assertEquals("Edited On Canvas", doc.findElementById("Svc_QA").getAttribute("name"));

        // 2. Save to disk (refreshes originalBytes baseline and clears document.dirty)
        byte[] savedBytes = doc.toBytes();
        doc.markSaved(savedBytes);
        assertFalse(doc.isDirty());

        // 3. Undo AFTER save
        stack.undo();
        assertEquals("Process Order", doc.findElementById("Svc_QA").getAttribute("name"),
                "In-memory DOM should be reverted to pre-edit name");

        // 4. Serialize again (e.g. for reloadRendererFromDocument or subsequent Save)
        String serializedAfterUndo = doc.toXmlString();
        assertTrue(serializedAfterUndo.contains("name=\"Process Order\""),
                "QA-001 REGRESSION: After Save + Undo of ApplyGraphicalSyncCommand, "
                        + "document.toXmlString()/toBytes() must emit the undone state ('Process Order'), "
                        + "not the stale saved bytes ('Edited On Canvas')!");
        assertFalse(serializedAfterUndo.contains("name=\"Edited On Canvas\""),
                "QA-001 REGRESSION: Saved post-edit state must not leak back after undo!");
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-002 (High):
     * XmlPreservationMerger.preserveExtensionElements uses key (ns|local|id|name),
     * so multiple extension children with the same tag and no id/name (e.g., multiple
     * flowable:executionListener or activiti:in mappings) are dropped if the renderer keeps only one!
     */
    @Test
    void qa002_graphicalMergeMustPreserveMultipleSameTagExtensionElementsWithoutIdOrName() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);

        // Simulate renderer keeping only the first executionListener (or stripping the second) during a rename
        String rendererOutput = RICH_MULTI_VENDOR_FIXTURE
                .replace("name=\"Process Order\"", "name=\"Process Order Renamed\"")
                .replace("<flowable:executionListener event=\"end\" class=\"com.qa.EndListener\"/>", "");

        doc.applyGraphicalXmlUpdate(rendererOutput);
        Document merged = independentParse(doc.toBytes());
        NodeList listeners = merged.getElementsByTagNameNS(FLOWABLE_NS, "executionListener");
        assertEquals(2, listeners.getLength(),
                "QA-002 REGRESSION: Both flowable:executionListener elements (start & end) must be preserved across graphical merge!");
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-003 (High):
     * XmlPreservationMerger only indexes elements with an 'id' attribute, so vendor attributes
     * on ID-less BPMN children (such as multiInstanceLoopCharacteristics flowable:collection,
     * errorEventDefinition flowable:errorVariableName, timeCycle flowable:endDate) are lost
     * if the renderer strips unknown attributes during a graphical edit.
     */
    @Test
    void qa003_graphicalMergeMustPreserveVendorAttributesOnIdLessChildElements() throws Exception {
        String withIdLessVendorAttrs = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:flowable="http://flowable.org/bpmn"
                                   id="Def_MI" targetNamespace="http://qa.example/mi">
                  <bpmn2:process id="P_MI" isExecutable="true">
                    <bpmn2:userTask id="Task_MI" name="Approve">
                      <bpmn2:multiInstanceLoopCharacteristics isSequential="false"
                          flowable:collection="${approvers}" flowable:elementVariable="approver"/>
                    </bpmn2:userTask>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        // Simulate renderer renaming Task_MI and stripping flowable:* attributes from the ID-less multiInstanceLoopCharacteristics
        String rendererStripped = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   id="Def_MI" targetNamespace="http://qa.example/mi">
                  <bpmn2:process id="P_MI" isExecutable="true">
                    <bpmn2:userTask id="Task_MI" name="Approve Batch">
                      <bpmn2:multiInstanceLoopCharacteristics isSequential="false"/>
                    </bpmn2:userTask>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;

        BpmnDocument doc = BpmnDocument.fromString(withIdLessVendorAttrs);
        doc.applyGraphicalXmlUpdate(rendererStripped);
        Document merged = independentParse(doc.toBytes());
        Element mi = (Element) merged.getElementsByTagNameNS(BPMN2_NS, "multiInstanceLoopCharacteristics").item(0);
        assertEquals("${approvers}", mi.getAttributeNS(FLOWABLE_NS, "collection"),
                "QA-003 REGRESSION: flowable:collection on ID-less multiInstanceLoopCharacteristics must survive graphical merge!");
        assertEquals("approver", mi.getAttributeNS(FLOWABLE_NS, "elementVariable"),
                "QA-003 REGRESSION: flowable:elementVariable on ID-less multiInstanceLoopCharacteristics must survive graphical merge!");
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-004 (Medium):
     * CommandStack.executeCompound does not roll back earlier commands when a later child fails,
     * leaving the document half-mutated (unlike CompositeCommand).
     */
    @Test
    void qa004_commandStackExecuteCompoundMustRollbackOnFailure() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        CommandStack stack = new CommandStack();
        ICommand first = new SetAttributeCommand(doc, "Svc_QA", "name", "Half Mutated");
        ICommand failing = new ICommand() {
            @Override public String getLabel() { return "boom"; }
            @Override public void execute() { throw new IllegalStateException("Simulated failure"); }
            @Override public void undo() {}
        };

        assertThrows(IllegalStateException.class, () -> stack.executeCompound("Atomic Update", List.of(first, failing)));
        assertEquals("Process Order", doc.findElementById("Svc_QA").getAttribute("name"),
                "QA-004 REGRESSION: Failed compound transaction must roll back earlier commands!");
    }

    @Test
    void compositeCommandRollsBackCleanlyOnFailure() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        CommandStack stack = new CommandStack();
        ICommand first = new SetAttributeCommand(doc, "Svc_QA", "name", "Should Roll Back");
        ICommand failing = new ICommand() {
            @Override public String getLabel() { return "boom"; }
            @Override public void execute() { throw new IllegalStateException("Simulated failure"); }
            @Override public void undo() {}
        };

        assertThrows(IllegalStateException.class, () -> stack.execute(new CompositeCommand("Atomic", List.of(first, failing))));
        assertEquals("Process Order", doc.findElementById("Svc_QA").getAttribute("name"));
        assertFalse(stack.canUndo());
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-005 (Medium):
     * BpmnDocument.replaceFromSourceXml does not re-evaluate graphicalReadOnlyReason when a
     * Choreography-only document gains a Process (or when a Process document becomes Choreography-only).
     */
    @Test
    void qa005_replaceFromSourceXmlMustReevaluateReadOnlyGuard() throws Exception {
        String choreoOnly = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_C">
                  <bpmn2:choreography id="Ch_1"/>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(choreoOnly);
        assertTrue(doc.isGraphicalReadOnly(), "Initially choreography-only => graphical read-only");

        // Now user replaces XML Source with a valid Process document
        doc.replaceFromSourceXml(RICH_MULTI_VENDOR_FIXTURE);
        assertFalse(doc.isGraphicalReadOnly(),
                "QA-005 REGRESSION: After replacing XML source with a Process diagram, graphicalReadOnly must clear!");
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-006 (Medium):
     * DiagramLayoutGenerator.generateMissingDi mutates root namespaces (adds xmlns:dc/xmlns:di)
     * even when createdCount == 0 on a complete Activiti/Flowable file using omgdc/omgdi prefixes!
     */
    @Test
    void qa006_layoutRepairNoOpMustNotMutateOmgdcDocument() throws Exception {
        String activitiCompleteDi = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                             xmlns:omgdc="http://www.omg.org/spec/DD/20100524/DC"
                             xmlns:omgdi="http://www.omg.org/spec/DD/20100524/DI"
                             id="Def_Act" targetNamespace="http://www.activiti.org/test">
                  <process id="P_Act" isExecutable="true">
                    <startEvent id="S1"/>
                    <endEvent id="E1"/>
                    <sequenceFlow id="F1" sourceRef="S1" targetRef="E1"/>
                  </process>
                  <bpmndi:BPMNDiagram id="D1">
                    <bpmndi:BPMNPlane id="Pl1" bpmnElement="P_Act">
                      <bpmndi:BPMNShape id="Sh_S1" bpmnElement="S1"><omgdc:Bounds x="10" y="10" width="36" height="36"/></bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="Sh_E1" bpmnElement="E1"><omgdc:Bounds x="120" y="10" width="36" height="36"/></bpmndi:BPMNShape>
                      <bpmndi:BPMNEdge id="Ed_F1" bpmnElement="F1">
                        <omgdi:waypoint x="46" y="28"/>
                        <omgdi:waypoint x="120" y="28"/>
                      </bpmndi:BPMNEdge>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(activitiCompleteDi);
        int created = DiagramLayoutGenerator.generateMissingDi(doc);
        assertEquals(0, created, "Complete DI must report 0 created");
        assertFalse(doc.getDefinitionsElement().hasAttribute("xmlns:dc"),
                "QA-006 REGRESSION: No-op generateMissingDi must not inject xmlns:dc into complete omgdc document!");
        assertFalse(doc.getDefinitionsElement().hasAttribute("xmlns:di"),
                "QA-006 REGRESSION: No-op generateMissingDi must not inject xmlns:di into complete omgdi document!");
    }

    @Test
    void redoIsInvalidatedAfterNewEditAndEditorsAreIsolated() throws Exception {
        BpmnDocument docA = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        BpmnDocument docB = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        CommandStack stackA = new CommandStack();
        CommandStack stackB = new CommandStack();

        stackA.execute(new SetAttributeCommand(docA, "Svc_QA", "name", "Edit A1"));
        stackA.execute(new SetAttributeCommand(docA, "Svc_QA", "name", "Edit A2"));
        stackB.execute(new SetAttributeCommand(docB, "Svc_QA", "name", "Edit B1"));

        stackA.undo();
        assertTrue(stackA.canRedo());
        stackA.execute(new SetAttributeCommand(docA, "Svc_QA", "name", "Edit A3"));
        assertFalse(stackA.canRedo(), "New edit must invalidate redo history");
        assertEquals("Edit A3", docA.findElementById("Svc_QA").getAttribute("name"));
        assertEquals("Edit B1", docB.findElementById("Svc_QA").getAttribute("name"),
                "Per-editor isolation: stackA must not affect docB");
    }

    @Test
    void renameIdRejectsDuplicateAndUpdatesAllReferencesAndSchemaValidates() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(RICH_MULTI_VENDOR_FIXTURE);
        CommandStack stack = new CommandStack();

        assertThrows(IllegalArgumentException.class,
                () -> stack.execute(new RenameIdCommand(doc, "Svc_QA", "Start_QA")),
                "Renaming to an existing ID must throw");
        assertEquals("Svc_QA", doc.findElementById("Svc_QA").getAttribute("id"));

        stack.execute(new RenameIdCommand(doc, "Svc_QA", "Svc_QA_Renamed"));
        assertNotNull(doc.findElementById("Svc_QA_Renamed"));
        assertEquals("Svc_QA_Renamed", doc.findElementById("Flow_1").getAttribute("targetRef"));
        assertEquals("Svc_QA_Renamed", doc.findElementById("Flow_2").getAttribute("sourceRef"));
        assertEquals("Svc_QA_Renamed", doc.findElementById("Shape_Svc_QA").getAttribute("bpmnElement"));

        List<ValidationIssue> xsdErrors = new BpmnSchemaValidator().validate(doc).stream()
                .filter(i -> i.severity() == ValidationSeverity.ERROR).toList();
        assertTrue(xsdErrors.isEmpty(), "Renamed document must remain XSD valid: " + xsdErrors);
    }
}
