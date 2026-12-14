package com.bpmnstudio.jbpm.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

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
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataMappings;
import com.bpmnstudio.core.properties.DataMappings.Input;
import com.bpmnstudio.core.properties.DataMappings.MappingKind;
import com.bpmnstudio.core.properties.DataMappings.Output;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.ProcessVariables.Style;
import com.bpmnstudio.core.properties.ProcessVariables.Variable;

/**
 * Engine proof for the core data mapping model: the process XML is produced by
 * {@link ProcessVariables} and {@link DataMappings} (never hand-written mappings), then compiled and run on the
 * pinned jBPM 7.74.1.Final engine.
 *
 * <p>The work item task maps a process variable into one input ({@code Amount}), a constant into a second input
 * ({@code Mode}), and writes its {@code Result} output to a process variable ({@code status}) that is declared
 * automatically by the mapping command.
 */
public class CoreDataMappingEngineProofTest {

    private static final String BASE_PROCESS = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:drools="http://www.jboss.org/drools"
                               id="Definitions_DataProof"
                               targetNamespace="http://www.jboss.org/drools"
                               expressionLanguage="http://www.mvel.org/2.0"
                               typeLanguage="http://www.java.com/javaTypes">
              <bpmn2:process id="com.bpmnstudio.jbpm.DataProof" name="Data Proof"
                             drools:packageName="com.bpmnstudio.jbpm" drools:version="1.0" isExecutable="true">
                <bpmn2:startEvent id="Start_1">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:task id="Task_Work" name="Work" drools:taskName="ProofWork">
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                </bpmn2:task>
                <bpmn2:endEvent id="End_1">
                  <bpmn2:incoming>Flow_2</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Task_Work"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_Work" targetRef="End_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    /** Hand-formatted XML: no two tags share a line, and no root element sits on the line of its parent's tag. */
    static void assertHandFormatted(String xml) {
        for (String line : xml.split("\n")) {
            assertFalse(line.matches(".*</[^>]+>\\s*<.*"), "closing and opening tags share a line: " + line);
            assertFalse(line.matches(".*/>\\s*<.*"), "self-closing tag followed by a tag on one line: " + line);
            assertFalse(line.matches(".*<bpmn2:(process|task|definitions)[^>]*>\\s*<.*"),
                    "parent tag and child share a line: " + line);
        }
    }

    private static final String USER_TASK_PROCESS = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:drools="http://www.jboss.org/drools"
                               id="Definitions_UserTaskProof"
                               targetNamespace="http://www.jboss.org/drools"
                               expressionLanguage="http://www.mvel.org/2.0"
                               typeLanguage="http://www.java.com/javaTypes">
              <bpmn2:process id="com.bpmnstudio.jbpm.UserTaskProof" name="User Task Proof"
                             drools:packageName="com.bpmnstudio.jbpm" drools:version="1.0" isExecutable="true">
                <bpmn2:startEvent id="Start_1">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:userTask id="Task_Review" name="Manager Review">
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                </bpmn2:userTask>
                <bpmn2:endEvent id="End_1">
                  <bpmn2:incoming>Flow_2</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Task_Review"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_Review" targetRef="End_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static final String CALL_PARENT = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:drools="http://www.jboss.org/drools"
                               id="Definitions_CallParent"
                               targetNamespace="http://www.jboss.org/drools"
                               expressionLanguage="http://www.mvel.org/2.0"
                               typeLanguage="http://www.java.com/javaTypes">
              <bpmn2:process id="com.bpmnstudio.jbpm.CallParent" name="Call Parent"
                             drools:packageName="com.bpmnstudio.jbpm" drools:version="1.0" isExecutable="true">
                <bpmn2:startEvent id="Start_1">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:callActivity id="Call_Child" name="Child" calledElement="com.bpmnstudio.jbpm.CallChild">
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                </bpmn2:callActivity>
                <bpmn2:endEvent id="End_1">
                  <bpmn2:incoming>Flow_2</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Call_Child"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Call_Child" targetRef="End_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static final String CALL_CHILD = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:drools="http://www.jboss.org/drools"
                               id="Definitions_CallChild"
                               targetNamespace="http://www.jboss.org/drools"
                               expressionLanguage="http://www.mvel.org/2.0"
                               typeLanguage="http://www.java.com/javaTypes">
              <bpmn2:process id="com.bpmnstudio.jbpm.CallChild" name="Call Child"
                             drools:packageName="com.bpmnstudio.jbpm" drools:version="1.0" isExecutable="true">
                <bpmn2:startEvent id="CStart">
                  <bpmn2:outgoing>CFlow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:scriptTask id="CDouble" name="Double" scriptFormat="http://www.java.com/java">
                  <bpmn2:incoming>CFlow_1</bpmn2:incoming>
                  <bpmn2:outgoing>CFlow_2</bpmn2:outgoing>
                  <bpmn2:script>kcontext.setVariable("childResult", ((Integer) kcontext.getVariable("childAmount")) * 2);</bpmn2:script>
                </bpmn2:scriptTask>
                <bpmn2:endEvent id="CEnd">
                  <bpmn2:incoming>CFlow_2</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="CFlow_1" sourceRef="CStart" targetRef="CDouble"/>
                <bpmn2:sequenceFlow id="CFlow_2" sourceRef="CDouble" targetRef="CEnd"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    /**
     * A call activity maps the parent variable amount into the child process input childAmount, and the child output
     * childResult back into the parent variable total. Both sides are built with core DataMappings and ProcessVariables
     * and run in one KieHelper.
     */
    @Test
    void callActivityMapsVariablesInAndOutOfTheCalledProcess() throws Exception {
        BpmnDocument parent = BpmnDocument.fromString(CALL_PARENT);
        CommandStack parentStack = new CommandStack();
        parentStack.execute(ProcessVariables.write(parent, "com.bpmnstudio.jbpm.CallParent", Style.PROPERTY, null, null,
                List.of(new Variable("amount", "Integer", "", -1))));
        parentStack.execute(DataMappings.write(parent, "Call_Child",
                List.of(new Input("childAmount", "Integer", MappingKind.VARIABLE, "amount", "", -1)),
                List.of(new Output("childResult", "Integer", "total", -1))));
        assertHandFormatted(new String(parent.toBytes(), StandardCharsets.UTF_8));

        BpmnDocument child = BpmnDocument.fromString(CALL_CHILD);
        new CommandStack().execute(ProcessVariables.write(child, "com.bpmnstudio.jbpm.CallChild", Style.PROPERTY, null,
                null, List.of(new Variable("childAmount", "Integer", "", -1),
                        new Variable("childResult", "Integer", "", -1))));

        KieHelper kieHelper = new KieHelper();
        kieHelper.addResource(ResourceFactory.newByteArrayResource(child.toBytes())
                .setSourcePath("call-child.bpmn2"), ResourceType.BPMN2);
        kieHelper.addResource(ResourceFactory.newByteArrayResource(parent.toBytes())
                .setSourcePath("call-parent.bpmn2"), ResourceType.BPMN2);
        Results results = kieHelper.verify();
        List<Message> errors = results.getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(), "jBPM 7.74.1.Final KieHelper reported build errors: " + errors);

        KieSession ksession = kieHelper.build().newKieSession();
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("amount", 250);
            ProcessInstance pi = ksession.startProcess("com.bpmnstudio.jbpm.CallParent", params);
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());
            assertEquals(500, ((WorkflowProcessInstance) pi).getVariable("total"),
                    "the child result must come back into the parent variable total");
        } finally {
            ksession.dispose();
        }
    }

    /** A user task with TaskName as a constant and ActorId from a process variable, both set through core mappings. */
    @Test
    void userTaskInputsReachTheHumanTaskHandler() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(USER_TASK_PROCESS);
        CommandStack stack = new CommandStack();
        stack.execute(ProcessVariables.write(doc, "com.bpmnstudio.jbpm.UserTaskProof", Style.PROPERTY, null, null,
                List.of(new Variable("approver", "String", "", -1))));
        stack.execute(DataMappings.write(doc, "Task_Review",
                List.of(
                        new Input("TaskName", "String", MappingKind.VALUE, "", "ManagerReview", -1),
                        new Input("ActorId", "String", MappingKind.VARIABLE, "approver", "", -1)),
                List.of()));
        byte[] saved = doc.toBytes();
        assertHandFormatted(new String(saved, StandardCharsets.UTF_8));

        KieHelper kieHelper = new KieHelper();
        kieHelper.addResource(ResourceFactory.newByteArrayResource(saved).setSourcePath("user-task-proof.bpmn2"),
                ResourceType.BPMN2);
        Results results = kieHelper.verify();
        List<Message> errors = results.getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(), "jBPM 7.74.1.Final KieHelper reported build errors: " + errors);

        KieSession ksession = kieHelper.build().newKieSession();
        try {
            AtomicReference<Map<String, Object>> seen = new AtomicReference<>();
            ksession.getWorkItemManager().registerWorkItemHandler("Human Task", new WorkItemHandler() {
                @Override
                public void executeWorkItem(WorkItem workItem, WorkItemManager manager) {
                    seen.set(new HashMap<>(workItem.getParameters()));
                    manager.completeWorkItem(workItem.getId(), Map.of());
                }

                @Override
                public void abortWorkItem(WorkItem workItem, WorkItemManager manager) {
                }
            });
            Map<String, Object> params = new HashMap<>();
            params.put("approver", "john");
            ProcessInstance pi = ksession.startProcess("com.bpmnstudio.jbpm.UserTaskProof", params);
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());

            Map<String, Object> received = seen.get();
            assertNotNull(received, "the human task handler must have been invoked");
            assertEquals("ManagerReview", received.get("TaskName"), "TaskName constant reaches the task");
            assertEquals("john", received.get("ActorId"), "ActorId variable reaches the task");
        } finally {
            ksession.dispose();
        }
    }

    @Test
    void coreBuiltMappingsReachTheWorkItemHandlerAndTheOutputSetsTheVariable() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(BASE_PROCESS);
        CommandStack stack = new CommandStack();
        stack.execute(ProcessVariables.write(doc, "com.bpmnstudio.jbpm.DataProof", Style.PROPERTY, null, null,
                List.of(new Variable("amount", "Integer", "", -1))));
        stack.execute(DataMappings.write(doc, "Task_Work",
                List.of(
                        new Input("Amount", "Integer", MappingKind.VARIABLE, "amount", "", -1),
                        new Input("Mode", "String", MappingKind.VALUE, "", "fast", -1)),
                List.of(new Output("Result", "String", "status", -1))));

        byte[] saved = doc.toBytes();
        String xml = new String(saved, StandardCharsets.UTF_8);
        assertHandFormatted(xml);

        KieHelper kieHelper = new KieHelper();
        kieHelper.addResource(ResourceFactory.newByteArrayResource(saved).setSourcePath("data-proof.bpmn2"),
                ResourceType.BPMN2);
        Results results = kieHelper.verify();
        List<Message> errors = results.getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(), "jBPM 7.74.1.Final KieHelper reported build errors: " + errors);

        KieBase kieBase = kieHelper.build();
        KieSession ksession = kieBase.newKieSession();
        try {
            AtomicReference<Map<String, Object>> seen = new AtomicReference<>();
            ksession.getWorkItemManager().registerWorkItemHandler("ProofWork", new WorkItemHandler() {
                @Override
                public void executeWorkItem(WorkItem workItem, WorkItemManager manager) {
                    seen.set(new HashMap<>(workItem.getParameters()));
                    manager.completeWorkItem(workItem.getId(), Map.of("Result", "APPROVED"));
                }

                @Override
                public void abortWorkItem(WorkItem workItem, WorkItemManager manager) {
                }
            });

            Map<String, Object> params = new HashMap<>();
            params.put("amount", 250);
            ProcessInstance pi = ksession.startProcess("com.bpmnstudio.jbpm.DataProof", params);
            assertEquals(ProcessInstance.STATE_COMPLETED, pi.getState());

            Map<String, Object> received = seen.get();
            assertNotNull(received, "work item handler must have been invoked");
            assertEquals(250, received.get("Amount"), "variable input must carry the process variable value");
            assertEquals("fast", received.get("Mode"), "constant input must carry the assigned value");
            assertEquals("APPROVED", ((WorkflowProcessInstance) pi).getVariable("status"),
                    "output must be written to the mapped process variable");
        } finally {
            ksession.dispose();
        }
    }
}
