package com.bpmnstudio.jbpm.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Independent QA Suite — Section 10 End-to-End Executable Workflow Scenarios
 * verified through BPMN Studio DOM editing + real pinned jBPM 7.74.1.Final execution
 * with deterministic local stubs.
 */
public class QaJbpmEndToEndWorkflowTest {

    private static KieBase buildAndVerify(byte[] bpmnBytes, String path) {
        KieHelper helper = new KieHelper();
        helper.addResource(ResourceFactory.newByteArrayResource(bpmnBytes).setSourcePath(path), ResourceType.BPMN2);
        Results results = helper.verify();
        List<Message> errors = results.getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(), "jBPM 7.74.1.Final build errors for " + path + ": " + errors);
        return helper.build();
    }

    /**
     * Scenario 1 (Section 10): Leave Approval — Human Task, Exclusive Gateway,
     * Approval and Rejection branches, Default flow; both paths verified.
     */
    @Test
    void leaveApprovalWorkflowExecutesBothApprovedAndRejectedPaths() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:drools="http://www.jboss.org/drools"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Def_Leave" targetNamespace="http://www.jboss.org/drools"
                                   expressionLanguage="http://www.mvel.org/2.0" typeLanguage="http://www.java.com/javaTypes">
                  <bpmn2:itemDefinition id="_approvedItem" structureRef="Boolean"/>
                  <bpmn2:itemDefinition id="_outcomeItem" structureRef="String"/>
                  <bpmn2:process id="com.qa.LeaveApproval" name="Leave Approval" drools:packageName="com.qa" isExecutable="true">
                    <bpmn2:property id="approved" itemSubjectRef="_approvedItem" name="approved"/>
                    <bpmn2:property id="outcome" itemSubjectRef="_outcomeItem" name="outcome"/>
                    <bpmn2:startEvent id="Start_Leave"><bpmn2:outgoing>F1</bpmn2:outgoing></bpmn2:startEvent>
                    <bpmn2:userTask id="HT_Review" name="Manager Review">
                      <bpmn2:incoming>F1</bpmn2:incoming>
                      <bpmn2:outgoing>F2</bpmn2:outgoing>
                      <bpmn2:ioSpecification id="io_ht">
                        <bpmn2:dataInput id="HT_TaskName" name="TaskName"/>
                        <bpmn2:dataOutput id="HT_ApprovedOut" name="ApprovedOut"/>
                        <bpmn2:inputSet id="is_ht"><bpmn2:dataInputRefs>HT_TaskName</bpmn2:dataInputRefs></bpmn2:inputSet>
                        <bpmn2:outputSet id="os_ht"><bpmn2:dataOutputRefs>HT_ApprovedOut</bpmn2:dataOutputRefs></bpmn2:outputSet>
                      </bpmn2:ioSpecification>
                      <bpmn2:dataInputAssociation id="dia_ht">
                        <bpmn2:targetRef>HT_TaskName</bpmn2:targetRef>
                        <bpmn2:assignment id="as_ht">
                          <bpmn2:from xsi:type="bpmn2:tFormalExpression">ManagerReview</bpmn2:from>
                          <bpmn2:to xsi:type="bpmn2:tFormalExpression">HT_TaskName</bpmn2:to>
                        </bpmn2:assignment>
                      </bpmn2:dataInputAssociation>
                      <bpmn2:dataOutputAssociation id="doa_ht">
                        <bpmn2:sourceRef>HT_ApprovedOut</bpmn2:sourceRef>
                        <bpmn2:targetRef>approved</bpmn2:targetRef>
                      </bpmn2:dataOutputAssociation>
                    </bpmn2:userTask>
                    <bpmn2:exclusiveGateway id="Gw_Decision" gatewayDirection="Diverging" default="F_Reject">
                      <bpmn2:incoming>F2</bpmn2:incoming>
                      <bpmn2:outgoing>F_Approve</bpmn2:outgoing>
                      <bpmn2:outgoing>F_Reject</bpmn2:outgoing>
                    </bpmn2:exclusiveGateway>
                    <bpmn2:scriptTask id="ST_Approve" name="Record Approved" scriptFormat="http://www.java.com/java">
                      <bpmn2:incoming>F_Approve</bpmn2:incoming><bpmn2:outgoing>F3</bpmn2:outgoing>
                      <bpmn2:script>kcontext.setVariable("outcome", "APPROVED");</bpmn2:script>
                    </bpmn2:scriptTask>
                    <bpmn2:scriptTask id="ST_Reject" name="Record Rejected" scriptFormat="http://www.java.com/java">
                      <bpmn2:incoming>F_Reject</bpmn2:incoming><bpmn2:outgoing>F4</bpmn2:outgoing>
                      <bpmn2:script>kcontext.setVariable("outcome", "REJECTED");</bpmn2:script>
                    </bpmn2:scriptTask>
                    <bpmn2:endEvent id="End_A"><bpmn2:incoming>F3</bpmn2:incoming></bpmn2:endEvent>
                    <bpmn2:endEvent id="End_R"><bpmn2:incoming>F4</bpmn2:incoming></bpmn2:endEvent>
                    <bpmn2:sequenceFlow id="F1" sourceRef="Start_Leave" targetRef="HT_Review"/>
                    <bpmn2:sequenceFlow id="F2" sourceRef="HT_Review" targetRef="Gw_Decision"/>
                    <bpmn2:sequenceFlow id="F_Approve" sourceRef="Gw_Decision" targetRef="ST_Approve">
                      <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression" language="http://www.java.com/java">return Boolean.TRUE.equals(approved);</bpmn2:conditionExpression>
                    </bpmn2:sequenceFlow>
                    <bpmn2:sequenceFlow id="F_Reject" sourceRef="Gw_Decision" targetRef="ST_Reject"/>
                    <bpmn2:sequenceFlow id="F3" sourceRef="ST_Approve" targetRef="End_A"/>
                    <bpmn2:sequenceFlow id="F4" sourceRef="ST_Reject" targetRef="End_R"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;

        BpmnDocument doc = BpmnDocument.fromString(xml);
        new CommandStack().execute(new SetAttributeCommand(doc, "HT_Review", "name", "Line Manager Review"));
        List<ValidationIssue> coreErrors = new CoreBpmnValidator().validate(doc).stream()
                .filter(i -> i.severity() == ValidationSeverity.ERROR).toList();
        assertTrue(coreErrors.isEmpty(), "Core validation errors: " + coreErrors);

        KieBase kbase = buildAndVerify(doc.toBytes(), "leave-approval.bpmn2");

        // Path 1: Approved
        KieSession ks1 = kbase.newKieSession();
        try {
            ks1.getWorkItemManager().registerWorkItemHandler("Human Task", new WorkItemHandler() {
                @Override public void executeWorkItem(WorkItem wi, WorkItemManager mgr) {
                    assertEquals("ManagerReview", wi.getParameter("TaskName"));
                    mgr.completeWorkItem(wi.getId(), Map.of("ApprovedOut", Boolean.TRUE));
                }
                @Override public void abortWorkItem(WorkItem wi, WorkItemManager mgr) {}
            });
            ProcessInstance pi = ks1.startProcess("com.qa.LeaveApproval", new HashMap<>());
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());
            assertEquals("APPROVED", ((WorkflowProcessInstance) pi).getVariable("outcome"));
        } finally {
            ks1.dispose();
        }

        // Path 2: Rejected (default flow)
        KieSession ks2 = kbase.newKieSession();
        try {
            ks2.getWorkItemManager().registerWorkItemHandler("Human Task", new WorkItemHandler() {
                @Override public void executeWorkItem(WorkItem wi, WorkItemManager mgr) {
                    mgr.completeWorkItem(wi.getId(), Map.of("ApprovedOut", Boolean.FALSE));
                }
                @Override public void abortWorkItem(WorkItem wi, WorkItemManager mgr) {}
            });
            ProcessInstance pi = ks2.startProcess("com.qa.LeaveApproval", new HashMap<>());
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());
            assertEquals("REJECTED", ((WorkflowProcessInstance) pi).getVariable("outcome"));
        } finally {
            ks2.dispose();
        }
    }

    /**
     * Scenario 2 & 4 (Section 10): Simulated Equipment Control & Parallel Split/Join —
     * Startup -> Parallel Monitoring & Diagnostics (verifying join waits for both) ->
     * Conditional Shutdown/Failure path using deterministic local stubs (no real equipment).
     */
    @Test
    void simulatedEquipmentControlParallelSplitJoinAndFailureBranch() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:drools="http://www.jboss.org/drools"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Def_Equip" targetNamespace="http://www.jboss.org/drools"
                                   expressionLanguage="http://www.mvel.org/2.0" typeLanguage="http://www.java.com/javaTypes">
                  <bpmn2:itemDefinition id="_healthyItem" structureRef="Boolean"/>
                  <bpmn2:itemDefinition id="_finalStateItem" structureRef="String"/>
                  <bpmn2:process id="com.qa.EquipmentControl" name="Simulated Equipment Control" drools:packageName="com.qa" isExecutable="true">
                    <bpmn2:property id="healthy" itemSubjectRef="_healthyItem" name="healthy"/>
                    <bpmn2:property id="finalState" itemSubjectRef="_finalStateItem" name="finalState"/>
                    <bpmn2:startEvent id="Start_Eq"><bpmn2:outgoing>F1</bpmn2:outgoing></bpmn2:startEvent>
                    <bpmn2:task id="T_Startup" name="Simulated Startup" drools:taskName="SimStartup">
                      <bpmn2:incoming>F1</bpmn2:incoming><bpmn2:outgoing>F2</bpmn2:outgoing>
                    </bpmn2:task>
                    <bpmn2:parallelGateway id="Gw_Split" gatewayDirection="Diverging">
                      <bpmn2:incoming>F2</bpmn2:incoming>
                      <bpmn2:outgoing>F_Mon</bpmn2:outgoing>
                      <bpmn2:outgoing>F_Diag</bpmn2:outgoing>
                    </bpmn2:parallelGateway>
                    <bpmn2:task id="T_Monitor" name="Monitor Temp" drools:taskName="SimMonitor">
                      <bpmn2:incoming>F_Mon</bpmn2:incoming><bpmn2:outgoing>F_MonJ</bpmn2:outgoing>
                    </bpmn2:task>
                    <bpmn2:task id="T_Diag" name="Run Diagnostics" drools:taskName="SimDiag">
                      <bpmn2:incoming>F_Diag</bpmn2:incoming><bpmn2:outgoing>F_DiagJ</bpmn2:outgoing>
                    </bpmn2:task>
                    <bpmn2:parallelGateway id="Gw_Join" gatewayDirection="Converging">
                      <bpmn2:incoming>F_MonJ</bpmn2:incoming>
                      <bpmn2:incoming>F_DiagJ</bpmn2:incoming>
                      <bpmn2:outgoing>F_Check</bpmn2:outgoing>
                    </bpmn2:parallelGateway>
                    <bpmn2:exclusiveGateway id="Gw_Health" gatewayDirection="Diverging" default="F_Fail">
                      <bpmn2:incoming>F_Check</bpmn2:incoming>
                      <bpmn2:outgoing>F_Ok</bpmn2:outgoing>
                      <bpmn2:outgoing>F_Fail</bpmn2:outgoing>
                    </bpmn2:exclusiveGateway>
                    <bpmn2:scriptTask id="ST_NormalShutdown" name="Normal Shutdown" scriptFormat="http://www.java.com/java">
                      <bpmn2:incoming>F_Ok</bpmn2:incoming><bpmn2:outgoing>F_End1</bpmn2:outgoing>
                      <bpmn2:script>kcontext.setVariable("finalState", "CLEAN_SHUTDOWN");</bpmn2:script>
                    </bpmn2:scriptTask>
                    <bpmn2:scriptTask id="ST_EmergencyStop" name="Emergency Stop" scriptFormat="http://www.java.com/java">
                      <bpmn2:incoming>F_Fail</bpmn2:incoming><bpmn2:outgoing>F_End2</bpmn2:outgoing>
                      <bpmn2:script>kcontext.setVariable("finalState", "EMERGENCY_STOP");</bpmn2:script>
                    </bpmn2:scriptTask>
                    <bpmn2:endEvent id="End_Ok"><bpmn2:incoming>F_End1</bpmn2:incoming></bpmn2:endEvent>
                    <bpmn2:endEvent id="End_Fail"><bpmn2:incoming>F_End2</bpmn2:incoming></bpmn2:endEvent>
                    <bpmn2:sequenceFlow id="F1" sourceRef="Start_Eq" targetRef="T_Startup"/>
                    <bpmn2:sequenceFlow id="F2" sourceRef="T_Startup" targetRef="Gw_Split"/>
                    <bpmn2:sequenceFlow id="F_Mon" sourceRef="Gw_Split" targetRef="T_Monitor"/>
                    <bpmn2:sequenceFlow id="F_Diag" sourceRef="Gw_Split" targetRef="T_Diag"/>
                    <bpmn2:sequenceFlow id="F_MonJ" sourceRef="T_Monitor" targetRef="Gw_Join"/>
                    <bpmn2:sequenceFlow id="F_DiagJ" sourceRef="T_Diag" targetRef="Gw_Join"/>
                    <bpmn2:sequenceFlow id="F_Check" sourceRef="Gw_Join" targetRef="Gw_Health"/>
                    <bpmn2:sequenceFlow id="F_Ok" sourceRef="Gw_Health" targetRef="ST_NormalShutdown">
                      <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression" language="http://www.java.com/java">return Boolean.TRUE.equals(healthy);</bpmn2:conditionExpression>
                    </bpmn2:sequenceFlow>
                    <bpmn2:sequenceFlow id="F_Fail" sourceRef="Gw_Health" targetRef="ST_EmergencyStop"/>
                    <bpmn2:sequenceFlow id="F_End1" sourceRef="ST_NormalShutdown" targetRef="End_Ok"/>
                    <bpmn2:sequenceFlow id="F_End2" sourceRef="ST_EmergencyStop" targetRef="End_Fail"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;

        BpmnDocument doc = BpmnDocument.fromString(xml);
        new CommandStack().execute(new SetAttributeCommand(doc, "T_Startup", "name", "Simulated Startup v2"));
        KieBase kbase = buildAndVerify(doc.toBytes(), "equipment-control.bpmn2");

        KieSession ks = kbase.newKieSession();
        try {
            List<String> executed = new ArrayList<>();
            List<Long> pendingDiagIds = new ArrayList<>();
            ks.getWorkItemManager().registerWorkItemHandler("SimStartup", new WorkItemHandler() {
                @Override public void executeWorkItem(WorkItem wi, WorkItemManager mgr) {
                    executed.add("SimStartup");
                    mgr.completeWorkItem(wi.getId(), Map.of());
                }
                @Override public void abortWorkItem(WorkItem wi, WorkItemManager mgr) {}
            });
            ks.getWorkItemManager().registerWorkItemHandler("SimMonitor", new WorkItemHandler() {
                @Override public void executeWorkItem(WorkItem wi, WorkItemManager mgr) {
                    executed.add("SimMonitor");
                    mgr.completeWorkItem(wi.getId(), Map.of());
                }
                @Override public void abortWorkItem(WorkItem wi, WorkItemManager mgr) {}
            });
            ks.getWorkItemManager().registerWorkItemHandler("SimDiag", new WorkItemHandler() {
                @Override public void executeWorkItem(WorkItem wi, WorkItemManager mgr) {
                    executed.add("SimDiag");
                    pendingDiagIds.add(wi.getId()); // hold to prove parallel join waits!
                }
                @Override public void abortWorkItem(WorkItem wi, WorkItemManager mgr) {}
            });

            // Start with healthy=false; verify join waits until SimDiag completes
            Map<String, Object> vars = new HashMap<>();
            vars.put("healthy", Boolean.FALSE);
            ProcessInstance pi = ks.startProcess("com.qa.EquipmentControl", vars);
            assertEquals(ProcessInstance.STATE_ACTIVE, pi.getState(),
                    "Parallel join MUST wait while SimDiag branch is still active");
            assertEquals("SimStartup", executed.get(0));
            assertEquals(java.util.Set.of("SimStartup", "SimMonitor", "SimDiag"), java.util.Set.copyOf(executed));
            assertEquals(3, executed.size());
            assertEquals(1, pendingDiagIds.size());

            // Complete SimDiag -> join fires -> failure branch executes EMERGENCY_STOP
            ks.getWorkItemManager().completeWorkItem(pendingDiagIds.get(0), Map.of());
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());
            assertEquals("EMERGENCY_STOP", ((WorkflowProcessInstance) pi).getVariable("finalState"));
        } finally {
            ks.dispose();
        }
    }
}
