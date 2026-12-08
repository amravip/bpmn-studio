package com.bpmnstudio.jbpm.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.kie.api.KieBase;
import org.kie.api.builder.Message;
import org.kie.api.builder.Results;
import org.kie.api.io.ResourceType;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.process.ProcessInstance;
import org.kie.api.runtime.process.WorkItem;
import org.kie.api.runtime.process.WorkItemHandler;
import org.kie.api.runtime.process.WorkItemManager;
import org.kie.api.runtime.process.WorkflowProcessInstance;
import org.kie.internal.io.ResourceFactory;
import org.kie.internal.utils.KieHelper;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Isolated FR-09 acceptance test against the real pinned jBPM 7.74.1.Final engine.
 *
 * <p>Proves that a representative jBPM process with variables, gateway conditions,
 * and a custom Work Item task edited and saved through BPMN Studio's core DOM
 * and command stack compiles with zero KIE errors and executes end-to-end on jBPM 7.74.1.Final.
 */
public class JbpmEngineRoundTripExecutionTest {

    private static final String JBPM_ORDER_PROCESS = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                               xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                               xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                               xmlns:drools="http://www.jboss.org/drools"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               id="Definitions_JbpmOrder"
                               targetNamespace="http://www.jboss.org/drools"
                               expressionLanguage="http://www.mvel.org/2.0"
                               typeLanguage="http://www.java.com/javaTypes">
              <bpmn2:itemDefinition id="_amountItem" structureRef="Integer"/>
              <bpmn2:itemDefinition id="_statusItem" structureRef="String"/>
              <bpmn2:process id="com.bpmnstudio.jbpm.OrderApproval"
                             name="Order Approval"
                             drools:packageName="com.bpmnstudio.jbpm"
                             drools:version="1.0"
                             isExecutable="true">
                <bpmn2:property id="amount" itemSubjectRef="_amountItem" name="amount"/>
                <bpmn2:property id="status" itemSubjectRef="_statusItem" name="status"/>

                <bpmn2:startEvent id="Start_1" name="Order Received">
                  <bpmn2:outgoing>Flow_Start_Gw</bpmn2:outgoing>
                </bpmn2:startEvent>

                <bpmn2:exclusiveGateway id="Gw_Amount" name="High Value?" gatewayDirection="Diverging">
                  <bpmn2:incoming>Flow_Start_Gw</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_High</bpmn2:outgoing>
                  <bpmn2:outgoing>Flow_Standard</bpmn2:outgoing>
                </bpmn2:exclusiveGateway>

                <bpmn2:task id="Task_Charge" name="Charge Payment" drools:taskName="PaymentGateway">
                  <bpmn2:incoming>Flow_High</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_Charge_End</bpmn2:outgoing>
                  <bpmn2:ioSpecification id="ioSpec_1">
                    <bpmn2:dataInput id="Task_Charge_AmountInput" name="Amount"/>
                    <bpmn2:dataOutput id="Task_Charge_ResultOutput" name="Result"/>
                    <bpmn2:inputSet id="inSet_1">
                      <bpmn2:dataInputRefs>Task_Charge_AmountInput</bpmn2:dataInputRefs>
                    </bpmn2:inputSet>
                    <bpmn2:outputSet id="outSet_1">
                      <bpmn2:dataOutputRefs>Task_Charge_ResultOutput</bpmn2:dataOutputRefs>
                    </bpmn2:outputSet>
                  </bpmn2:ioSpecification>
                  <bpmn2:dataInputAssociation id="dia_1">
                    <bpmn2:sourceRef>amount</bpmn2:sourceRef>
                    <bpmn2:targetRef>Task_Charge_AmountInput</bpmn2:targetRef>
                  </bpmn2:dataInputAssociation>
                  <bpmn2:dataOutputAssociation id="doa_1">
                    <bpmn2:sourceRef>Task_Charge_ResultOutput</bpmn2:sourceRef>
                    <bpmn2:targetRef>status</bpmn2:targetRef>
                  </bpmn2:dataOutputAssociation>
                </bpmn2:task>

                <bpmn2:scriptTask id="Task_AutoApprove" name="Auto Approve" scriptFormat="http://www.java.com/java">
                  <bpmn2:incoming>Flow_Standard</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_Auto_End</bpmn2:outgoing>
                  <bpmn2:script>kcontext.setVariable("status", "AUTO_APPROVED");</bpmn2:script>
                </bpmn2:scriptTask>

                <bpmn2:endEvent id="End_High" name="Charged">
                  <bpmn2:incoming>Flow_Charge_End</bpmn2:incoming>
                </bpmn2:endEvent>

                <bpmn2:endEvent id="End_Standard" name="Auto Approved">
                  <bpmn2:incoming>Flow_Auto_End</bpmn2:incoming>
                </bpmn2:endEvent>

                <bpmn2:sequenceFlow id="Flow_Start_Gw" sourceRef="Start_1" targetRef="Gw_Amount"/>
                <bpmn2:sequenceFlow id="Flow_High" name="High" sourceRef="Gw_Amount" targetRef="Task_Charge">
                  <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression" language="http://www.java.com/java">return amount != null &amp;&amp; amount &gt;= 100;</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_Standard" name="Standard" sourceRef="Gw_Amount" targetRef="Task_AutoApprove">
                  <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression" language="http://www.java.com/java">return amount == null || amount &lt; 100;</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_Charge_End" sourceRef="Task_Charge" targetRef="End_High"/>
                <bpmn2:sequenceFlow id="Flow_Auto_End" sourceRef="Task_AutoApprove" targetRef="End_Standard"/>
              </bpmn2:process>
              <bpmndi:BPMNDiagram id="Diag_1">
                <bpmndi:BPMNPlane id="Plane_1" bpmnElement="com.bpmnstudio.jbpm.OrderApproval">
                  <bpmndi:BPMNShape id="Shape_Start_1" bpmnElement="Start_1">
                    <dc:Bounds x="100" y="150" width="36" height="36"/>
                  </bpmndi:BPMNShape>
                  <bpmndi:BPMNShape id="Shape_Task_Charge" bpmnElement="Task_Charge">
                    <dc:Bounds x="320" y="80" width="100" height="80"/>
                  </bpmndi:BPMNShape>
                </bpmndi:BPMNPlane>
              </bpmndi:BPMNDiagram>
            </bpmn2:definitions>
            """;

    @Test
    void editedAndSavedJbpmProcessCompilesAndExecutesOnJbpm774Engine() throws Exception {
        // 1. Open through BPMN Studio core model and apply real undoable commands
        BpmnDocument doc = BpmnDocument.fromString(JBPM_ORDER_PROCESS);
        CommandStack stack = new CommandStack();
        stack.execute(new SetAttributeCommand(doc, "Task_Charge", "name", "Charge Payment Gateway"));
        stack.execute(new RenameIdCommand(doc, "Task_Charge", "Task_PaymentGateway"));

        // Verify zero core semantic errors
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(doc);
        long errors = issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count();
        assertEquals(0, errors, "Edited jBPM fixture should have zero core semantic errors: " + issues);

        // 2. Serialize to bytes exactly as Eclipse Save does
        byte[] savedBytes = doc.toBytes();
        String savedXml = new String(savedBytes, StandardCharsets.UTF_8);
        assertTrue(savedXml.contains("Task_PaymentGateway"), "Renamed ID should be persisted");
        assertTrue(savedXml.contains("drools:taskName=\"PaymentGateway\""), "jBPM work item name must be preserved");

        // 3. Compile with real pinned jBPM 7.74.1.Final KieHelper
        KieHelper kieHelper = new KieHelper();
        kieHelper.addResource(
                ResourceFactory.newByteArrayResource(savedBytes).setSourcePath("order-approval.bpmn2"),
                ResourceType.BPMN2);

        Results results = kieHelper.verify();
        List<Message> buildErrors = results.getMessages(Message.Level.ERROR);
        assertTrue(buildErrors.isEmpty(), "jBPM 7.74.1.Final KieHelper reported build errors: " + buildErrors);

        KieBase kieBase = kieHelper.build();
        KieSession ksession = kieBase.newKieSession();
        try {
            AtomicBoolean workItemInvoked = new AtomicBoolean(false);
            ksession.getWorkItemManager().registerWorkItemHandler("PaymentGateway", new WorkItemHandler() {
                @Override
                public void executeWorkItem(WorkItem workItem, WorkItemManager manager) {
                    workItemInvoked.set(true);
                    Object amt = workItem.getParameter("Amount");
                    assertEquals(250, amt, "Input variable mapping Amount -> 250 must reach WorkItemHandler");
                    manager.completeWorkItem(workItem.getId(), Map.of("Result", "CHARGED_OK"));
                }

                @Override
                public void abortWorkItem(WorkItem workItem, WorkItemManager manager) {
                }
            });

            // 4. Execute High-Value branch (amount = 250 -> PaymentGateway custom work item)
            Map<String, Object> highParams = new HashMap<>();
            highParams.put("amount", 250);
            ProcessInstance highPi = ksession.startProcess("com.bpmnstudio.jbpm.OrderApproval", highParams);
            assertEquals(ProcessInstance.STATE_COMPLETED, highPi.getState());
            assertTrue(workItemInvoked.get(), "Custom jBPM WorkItemHandler must have executed");
            assertEquals("CHARGED_OK", ((WorkflowProcessInstance) highPi).getVariable("status"));

            // 5. Execute Standard branch (amount = 40 -> Java ScriptTask)
            Map<String, Object> lowParams = new HashMap<>();
            lowParams.put("amount", 40);
            ProcessInstance lowPi = ksession.startProcess("com.bpmnstudio.jbpm.OrderApproval", lowParams);
            assertEquals(ProcessInstance.STATE_COMPLETED, lowPi.getState());
            assertEquals("AUTO_APPROVED", ((WorkflowProcessInstance) lowPi).getVariable("status"));
        } finally {
            ksession.dispose();
        }
    }
}
