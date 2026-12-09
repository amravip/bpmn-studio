package com.bpmnstudio.tests.qa;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Independent QA Suite — Sections 6 & 8:
 * Comprehensive BPMN 2.0.2 Element Coverage (Tasks, Events, Gateways, Subprocesses,
 * Collaboration/Lanes, Data/Artifacts, Root Definitions, Choreography/Conversation)
 * and Negative/Prohibited Modeling Rule Validation.
 */
public class QaBpmnElementAndValidationTest {

    private static final String COMPREHENSIVE_BPMN_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                               xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                               xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               id="Def_Comprehensive"
                               targetNamespace="http://qa.example/comprehensive">
              <bpmn2:itemDefinition id="Item_1" structureRef="java.lang.String"/>
              <bpmn2:message id="Msg_1" name="OrderMsg" itemRef="Item_1"/>
              <bpmn2:signal id="Sig_1" name="CancelSig"/>
              <bpmn2:error id="Err_1" name="OrderErr" errorCode="ERR_01"/>
              <bpmn2:escalation id="Esc_1" name="OrderEsc" escalationCode="ESC_01"/>
              <bpmn2:dataStore id="DS_1" name="OrderDB"/>
              <bpmn2:collaboration id="Collab_1">
                <bpmn2:participant id="Part_Order" name="Order Pool" processRef="Proc_Main"/>
                <bpmn2:participant id="Part_Ext" name="External Partner"/>
                <bpmn2:messageFlow id="MF_1" sourceRef="Send_1" targetRef="Part_Ext"/>
                <bpmn2:textAnnotation id="Annot_1"><bpmn2:text>Collaboration note</bpmn2:text></bpmn2:textAnnotation>
                <bpmn2:association id="Assoc_1" sourceRef="Part_Order" targetRef="Annot_1"/>
              </bpmn2:collaboration>
              <bpmn2:process id="Proc_Main" name="Comprehensive Process" isExecutable="true">
                <bpmn2:laneSet id="LaneSet_1">
                  <bpmn2:lane id="Lane_1" name="Ops">
                    <bpmn2:flowNodeRef>Start_None</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_Generic</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_User</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_Service</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_Script</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_Manual</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Task_Rule</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Send_1</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Recv_1</bpmn2:flowNodeRef>
                    <bpmn2:flowNodeRef>Call_1</bpmn2:flowNodeRef>
                  </bpmn2:lane>
                </bpmn2:laneSet>
                <bpmn2:startEvent id="Start_None" name="Start"/>
                <bpmn2:task id="Task_Generic" name="Generic Task">
                  <bpmn2:standardLoopCharacteristics/>
                </bpmn2:task>
                <bpmn2:userTask id="Task_User" name="User Task">
                  <bpmn2:multiInstanceLoopCharacteristics isSequential="true"/>
                </bpmn2:userTask>
                <bpmn2:serviceTask id="Task_Service" name="Service Task">
                  <bpmn2:multiInstanceLoopCharacteristics isSequential="false"/>
                </bpmn2:serviceTask>
                <bpmn2:scriptTask id="Task_Script" name="Script Task" scriptFormat="javascript">
                  <bpmn2:script>var x = 1;</bpmn2:script>
                </bpmn2:scriptTask>
                <bpmn2:manualTask id="Task_Manual" name="Manual Task" isForCompensation="true"/>
                <bpmn2:businessRuleTask id="Task_Rule" name="Rule Task"/>
                <bpmn2:sendTask id="Send_1" name="Send Task" messageRef="Msg_1"/>
                <bpmn2:receiveTask id="Recv_1" name="Receive Task" messageRef="Msg_1"/>
                <bpmn2:callActivity id="Call_1" name="Call Sub" calledElement="Proc_Sub"/>
                <bpmn2:exclusiveGateway id="Gw_Excl" default="Flow_Default"/>
                <bpmn2:parallelGateway id="Gw_ParSplit"/>
                <bpmn2:parallelGateway id="Gw_ParJoin"/>
                <bpmn2:inclusiveGateway id="Gw_Incl" default="Flow_InclDef"/>
                <bpmn2:eventBasedGateway id="Gw_Event"/>
                <bpmn2:complexGateway id="Gw_Complex"/>
                <bpmn2:intermediateCatchEvent id="Catch_Timer">
                  <bpmn2:timerEventDefinition id="TD_1"><bpmn2:timeDuration xsi:type="bpmn2:tFormalExpression">PT5M</bpmn2:timeDuration></bpmn2:timerEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Msg">
                  <bpmn2:messageEventDefinition id="MD_1" messageRef="Msg_1"/>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Sig">
                  <bpmn2:signalEventDefinition id="SD_1" signalRef="Sig_1"/>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Cond">
                  <bpmn2:conditionalEventDefinition id="CD_1"><bpmn2:condition xsi:type="bpmn2:tFormalExpression">ready == true</bpmn2:condition></bpmn2:conditionalEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Esc">
                  <bpmn2:escalationEventDefinition id="ED_1" escalationRef="Esc_1"/>
                </bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Link">
                  <bpmn2:linkEventDefinition id="LD_1" name="LinkA"/>
                </bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Link">
                  <bpmn2:linkEventDefinition id="LD_2" name="LinkA"/>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:boundaryEvent id="Bound_Err" attachedToRef="Task_Service" cancelActivity="true">
                  <bpmn2:errorEventDefinition id="ErrD_1" errorRef="Err_1"/>
                </bpmn2:boundaryEvent>
                <bpmn2:boundaryEvent id="Bound_Timer" attachedToRef="Task_User" cancelActivity="false">
                  <bpmn2:timerEventDefinition id="TD_2"><bpmn2:timeCycle xsi:type="bpmn2:tFormalExpression">R3/PT1H</bpmn2:timeCycle></bpmn2:timerEventDefinition>
                </bpmn2:boundaryEvent>
                <bpmn2:subProcess id="Sub_Embedded" name="Embedded Sub">
                  <bpmn2:startEvent id="Sub_Start"/>
                  <bpmn2:task id="Sub_Task" name="Inner Task"/>
                  <bpmn2:endEvent id="Sub_End"/>
                  <bpmn2:sequenceFlow id="Sub_F1" sourceRef="Sub_Start" targetRef="Sub_Task"/>
                  <bpmn2:sequenceFlow id="Sub_F2" sourceRef="Sub_Task" targetRef="Sub_End"/>
                </bpmn2:subProcess>
                <bpmn2:subProcess id="Sub_Event" name="Event Sub" triggeredByEvent="true">
                  <bpmn2:startEvent id="ESub_Start" isInterrupting="false">
                    <bpmn2:signalEventDefinition id="SD_2" signalRef="Sig_1"/>
                  </bpmn2:startEvent>
                  <bpmn2:endEvent id="ESub_End"/>
                  <bpmn2:sequenceFlow id="ESub_F1" sourceRef="ESub_Start" targetRef="ESub_End"/>
                </bpmn2:subProcess>
                <bpmn2:transaction id="Tx_1" name="Payment Tx">
                  <bpmn2:startEvent id="Tx_Start"/>
                  <bpmn2:endEvent id="Tx_End"><bpmn2:cancelEventDefinition id="CanD_1"/></bpmn2:endEvent>
                  <bpmn2:sequenceFlow id="Tx_F1" sourceRef="Tx_Start" targetRef="Tx_End"/>
                </bpmn2:transaction>
                <bpmn2:adHocSubProcess id="AdHoc_1" name="AdHoc">
                  <bpmn2:task id="AdHoc_T1" name="Optional"/>
                </bpmn2:adHocSubProcess>
                <bpmn2:dataObject id="DO_1" name="Payload"/>
                <bpmn2:dataObjectReference id="DOR_1" name="Payload Ref" dataObjectRef="DO_1"/>
                <bpmn2:dataStoreReference id="DSR_1" name="OrderDB Ref" dataStoreRef="DS_1"/>
                <bpmn2:endEvent id="End_None"/>
                <bpmn2:endEvent id="End_Term"><bpmn2:terminateEventDefinition id="TermD_1"/></bpmn2:endEvent>
                <bpmn2:sequenceFlow id="F1" sourceRef="Start_None" targetRef="Task_Generic"/>
                <bpmn2:sequenceFlow id="F2" sourceRef="Task_Generic" targetRef="Task_User"/>
                <bpmn2:sequenceFlow id="F3" sourceRef="Task_User" targetRef="Task_Service"/>
                <bpmn2:sequenceFlow id="F4" sourceRef="Task_Service" targetRef="Task_Script"/>
                <bpmn2:sequenceFlow id="F5" sourceRef="Task_Script" targetRef="Task_Rule"/>
                <bpmn2:sequenceFlow id="F6" sourceRef="Task_Rule" targetRef="Send_1"/>
                <bpmn2:sequenceFlow id="F7" sourceRef="Send_1" targetRef="Recv_1"/>
                <bpmn2:sequenceFlow id="F8" sourceRef="Recv_1" targetRef="Call_1"/>
                <bpmn2:sequenceFlow id="F9" sourceRef="Call_1" targetRef="Gw_Excl"/>
                <bpmn2:sequenceFlow id="Flow_Default" sourceRef="Gw_Excl" targetRef="Gw_ParSplit"/>
                <bpmn2:sequenceFlow id="Flow_Cond" sourceRef="Gw_Excl" targetRef="End_Term">
                  <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression">abort == true</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="F10" sourceRef="Gw_ParSplit" targetRef="Catch_Timer"/>
                <bpmn2:sequenceFlow id="F11" sourceRef="Gw_ParSplit" targetRef="Sub_Embedded"/>
                <bpmn2:sequenceFlow id="F12" sourceRef="Catch_Timer" targetRef="Gw_ParJoin"/>
                <bpmn2:sequenceFlow id="F13" sourceRef="Sub_Embedded" targetRef="Gw_ParJoin"/>
                <bpmn2:sequenceFlow id="F14" sourceRef="Gw_ParJoin" targetRef="Gw_Incl"/>
                <bpmn2:sequenceFlow id="Flow_InclDef" sourceRef="Gw_Incl" targetRef="Gw_Event"/>
                <bpmn2:sequenceFlow id="F15" sourceRef="Gw_Event" targetRef="Catch_Msg"/>
                <bpmn2:sequenceFlow id="F16" sourceRef="Gw_Event" targetRef="Catch_Sig"/>
                <bpmn2:sequenceFlow id="F17" sourceRef="Catch_Msg" targetRef="Gw_Complex"/>
                <bpmn2:sequenceFlow id="F18" sourceRef="Catch_Sig" targetRef="Gw_Complex"/>
                <bpmn2:sequenceFlow id="F19" sourceRef="Gw_Complex" targetRef="Catch_Cond"/>
                <bpmn2:sequenceFlow id="F20" sourceRef="Catch_Cond" targetRef="Throw_Esc"/>
                <bpmn2:sequenceFlow id="F21" sourceRef="Throw_Esc" targetRef="Throw_Link"/>
                <bpmn2:sequenceFlow id="F22" sourceRef="Catch_Link" targetRef="Tx_1"/>
                <bpmn2:sequenceFlow id="F23" sourceRef="Tx_1" targetRef="AdHoc_1"/>
                <bpmn2:sequenceFlow id="F24" sourceRef="AdHoc_1" targetRef="End_None"/>
                <bpmn2:sequenceFlow id="F25" sourceRef="Bound_Err" targetRef="End_Term"/>
                <bpmn2:sequenceFlow id="F26" sourceRef="Bound_Timer" targetRef="End_None"/>
              </bpmn2:process>
              <bpmn2:process id="Proc_Sub" name="Called Sub" isExecutable="true">
                <bpmn2:startEvent id="PS_S"/>
                <bpmn2:endEvent id="PS_E"/>
                <bpmn2:sequenceFlow id="PS_F1" sourceRef="PS_S" targetRef="PS_E"/>
              </bpmn2:process>
              <bpmndi:BPMNDiagram id="Diag_Comp">
                <bpmndi:BPMNPlane id="Plane_Comp" bpmnElement="Collab_1">
                  <bpmndi:BPMNShape id="Sh_Part_Order" bpmnElement="Part_Order"><dc:Bounds x="50" y="50" width="900" height="400"/></bpmndi:BPMNShape>
                </bpmndi:BPMNPlane>
              </bpmndi:BPMNDiagram>
            </bpmn2:definitions>
            """;

    @Test
    void comprehensiveBpmn202ModelPassesOfflineXsdAndCoreValidationAndPreservesAllConstructs() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(COMPREHENSIVE_BPMN_FIXTURE);
        assertFalse(doc.isGraphicalReadOnly());

        List<ValidationIssue> xsdIssues = new BpmnSchemaValidator().validate(doc);
        List<ValidationIssue> xsdErrors = xsdIssues.stream()
                .filter(i -> i.severity() == ValidationSeverity.ERROR).toList();
        assertTrue(xsdErrors.isEmpty(), "Comprehensive BPMN 2.0.2 fixture must pass OMG XSD: " + xsdErrors);

        List<ValidationIssue> coreIssues = new CoreBpmnValidator().validate(doc);
        List<ValidationIssue> coreErrors = coreIssues.stream()
                .filter(i -> i.severity() == ValidationSeverity.ERROR).toList();
        assertTrue(coreErrors.isEmpty(), "Comprehensive BPMN 2.0.2 fixture must have 0 core errors: " + coreErrors);

        // Verify property sections work without throwing on EVERY element in the document
        for (var el : doc.getAllElements()) {
            String id = el.getAttribute("id");
            if (id != null && !id.isBlank()) {
                List<PropertySection> sections = BpmnPropertySections.forElement(doc, id);
                assertNotNull(sections, "Sections should never be null for element " + id);
            }
        }

        // Perform an edit and verify all constructs survive round-trip
        CommandStack stack = new CommandStack();
        stack.execute(new SetAttributeCommand(doc, "Task_User", "name", "User Task Updated"));
        String xml = doc.toXmlString();
        BpmnDocument reopened = BpmnDocument.fromString(xml);
        assertEquals("User Task Updated", reopened.findElementById("Task_User").getAttribute("name"));
        assertNotNull(reopened.findElementById("Tx_1"));
        assertNotNull(reopened.findElementById("AdHoc_1"));
        assertNotNull(reopened.findElementById("Sub_Event"));
        assertNotNull(reopened.findElementById("Collab_1"));
        assertNotNull(reopened.findElementById("MF_1"));
        assertNotNull(reopened.findElementById("DOR_1"));
        assertNotNull(reopened.findElementById("DSR_1"));
        assertNotNull(reopened.findElementById("Annot_1"));
    }

    @Test
    void coreValidatorCatchesAllProhibitedCombinations() throws Exception {
        String illegal = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   id="Def_Illegal" targetNamespace="http://qa.example/illegal">
                  <bpmn2:collaboration id="C_Bad">
                    <bpmn2:participant id="P_1" processRef="Proc_A"/>
                    <bpmn2:participant id="P_2" processRef="Proc_B"/>
                    <bpmn2:messageFlow id="MF_SamePool" sourceRef="A_T1" targetRef="A_T2"/>
                    <bpmn2:messageFlow id="MF_Dangling" sourceRef="MissingSrc" targetRef="MissingTgt"/>
                  </bpmn2:collaboration>
                  <bpmn2:process id="Proc_A" isExecutable="true">
                    <bpmn2:startEvent id="A_Start"/>
                    <bpmn2:task id="A_T1"/>
                    <bpmn2:task id="A_T2"/>
                    <bpmn2:task id="A_Orphan"/>
                    <bpmn2:exclusiveGateway id="A_Gw" default="F_NotMine"/>
                    <bpmn2:boundaryEvent id="B_OnGateway" attachedToRef="A_Gw"/>
                    <bpmn2:boundaryEvent id="B_MissingHost" attachedToRef="NoSuchActivity"/>
                    <bpmn2:endEvent id="A_End"/>
                    <bpmn2:sequenceFlow id="F_NotMine" sourceRef="A_Start" targetRef="A_T1"/>
                    <bpmn2:sequenceFlow id="F_CrossProc" sourceRef="A_T1" targetRef="B_T1"/>
                    <bpmn2:sequenceFlow id="F_Gw1" sourceRef="A_Gw" targetRef="A_T2"/>
                    <bpmn2:sequenceFlow id="F_Gw2" sourceRef="A_Gw" targetRef="A_End"/>
                  </bpmn2:process>
                  <bpmn2:process id="Proc_B" isExecutable="true">
                    <bpmn2:task id="B_T1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(illegal);
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(doc);
        Set<String> ruleIds = issues.stream().map(ValidationIssue::ruleId).collect(Collectors.toSet());

        assertTrue(ruleIds.contains("core.sequenceFlow.crossContainer"), "Cross-process sequence flow must error: " + ruleIds);
        assertTrue(ruleIds.contains("core.messageFlow.samePool"), "Same-pool message flow must error: " + ruleIds);
        assertTrue(ruleIds.contains("core.messageFlow.unresolvedSource"), "Unresolved messageFlow source must error");
        assertTrue(ruleIds.contains("core.messageFlow.unresolvedTarget"), "Unresolved messageFlow target must error");
        assertTrue(ruleIds.contains("core.boundaryEvent.invalidHost"), "Boundary event on gateway must error");
        assertTrue(ruleIds.contains("core.boundaryEvent.unresolvedAttachment"), "Boundary event with missing host must error");
        assertTrue(ruleIds.contains("core.gateway.invalidDefaultFlow"), "Invalid default flow must error");
        assertTrue(ruleIds.contains("core.gateway.missingCondition"), "Diverging gateway without condition must warn");
        assertTrue(ruleIds.contains("core.flowNode.disconnected"), "Disconnected orphan node must warn");

        // Verify suspicious reachability/gateway patterns are WARNING, not ERROR
        assertTrue(issues.stream().filter(i -> "core.flowNode.disconnected".equals(i.ruleId()))
                .allMatch(i -> i.severity() == ValidationSeverity.WARNING));
        assertTrue(issues.stream().filter(i -> "core.gateway.missingCondition".equals(i.ruleId()))
                .allMatch(i -> i.severity() == ValidationSeverity.WARNING));
    }

    @Test
    void renameIdUpdatesLaneFlowNodeRefAndGlobalReferences() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(COMPREHENSIVE_BPMN_FIXTURE);
        CommandStack stack = new CommandStack();

        // Rename Task_User -> Task_User_Renamed and verify Lane flowNodeRef + boundary attachedToRef + flows update
        stack.execute(new RenameIdCommand(doc, "Task_User", "Task_User_Renamed"));
        assertEquals("Task_User_Renamed", doc.findElementById("Bound_Timer").getAttribute("attachedToRef"));
        assertTrue(doc.toXmlString().contains("<bpmn2:flowNodeRef>Task_User_Renamed</bpmn2:flowNodeRef>"));

        // Rename Msg_1 -> Msg_Order_V2 and verify Send_1, Recv_1, Catch_Msg update
        stack.execute(new RenameIdCommand(doc, "Msg_1", "Msg_Order_V2"));
        assertEquals("Msg_Order_V2", doc.findElementById("Send_1").getAttribute("messageRef"));
        assertEquals("Msg_Order_V2", doc.findElementById("Recv_1").getAttribute("messageRef"));
        assertEquals("Msg_Order_V2", doc.findElementById("MD_1").getAttribute("messageRef"));

        // Undo both and verify original refs restored
        stack.undo();
        stack.undo();
        assertEquals("Msg_1", doc.findElementById("Send_1").getAttribute("messageRef"));
        assertEquals("Task_User", doc.findElementById("Bound_Timer").getAttribute("attachedToRef"));
    }
}
