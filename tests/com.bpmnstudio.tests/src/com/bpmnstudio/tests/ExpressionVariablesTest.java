package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.ExpressionVariables;
import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * Variables that expressions can read: the core ones declared by the document, and the engine ones that the Activiti,
 * Flowable and jBPM runtimes add. The fixture mirrors the shape of the example diagrams (form properties, result
 * variables, an initiator, multi-instance and Flowable task variables).
 */
public class ExpressionVariablesTest {

    static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:activiti="http://activiti.org/bpmn"
                               xmlns:flowable="http://flowable.org/bpmn"
                               id="Definitions_1" targetNamespace="http://example.org/vars">
              <bpmn2:process id="Process_1" name="Orders" isExecutable="true">
                <bpmn2:property id="amount" name="amount"/>
                <bpmn2:property id="status" name="status"/>
                <bpmn2:dataObject id="Doc_1" name="invoice"/>
                <bpmn2:startEvent id="Start_1" name="Start" activiti:initiator="initiator" flowable:initiator="initiator">
                  <bpmn2:extensionElements>
                    <activiti:formProperty id="orderId" name="Order" type="string"/>
                    <flowable:formProperty id="orderId" name="Order" type="string"/>
                  </bpmn2:extensionElements>
                </bpmn2:startEvent>
                <bpmn2:serviceTask id="Svc_1" name="Score" activiti:resultVariableName="score" flowable:resultVariableName="score"/>
                <bpmn2:scriptTask id="Script_1" name="Script" activiti:resultVariable="scriptOut" flowable:resultVariable="scriptOut"/>
                <bpmn2:userTask id="User_1" name="Review" flowable:taskIdVariableName="reviewTask" flowable:taskCompleterVariableName="reviewer"/>
                <bpmn2:userTask id="User_Multi" name="Each">
                  <bpmn2:multiInstanceLoopCharacteristics isSequential="false" activiti:elementVariable="item" activiti:elementIndexVariable="idx" flowable:elementVariable="item" flowable:elementIndexVariable="idx">
                    <bpmn2:inputDataItem id="In_1" name="items"/>
                  </bpmn2:multiInstanceLoopCharacteristics>
                </bpmn2:userTask>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Svc_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static ITargetRuntime runtime(String id) {
        return RuntimeRegistry.getInstance().findById(id).orElseThrow();
    }

    private static List<String> names(List<ExpressionVariable> vars) {
        return vars.stream().map(ExpressionVariable::name).collect(Collectors.toList());
    }

    private static ExpressionVariable find(List<ExpressionVariable> vars, String name) {
        return vars.stream().filter(v -> v.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("Variable not listed: " + name + " in " + names(vars)));
    }

    @Test
    void coreVariablesComeFromTheDocument() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);

        List<ExpressionVariable> inMulti = ExpressionVariables.standard(doc, "User_Multi");
        assertEquals("Process", find(inMulti, "amount").source());
        assertEquals("Process", find(inMulti, "status").source());
        assertEquals("Data objects", find(inMulti, "invoice").source());
        assertEquals("Multi-instance", find(inMulti, "items").source());

        assertTrue(ExpressionVariables.standard(doc, null).isEmpty());
        assertTrue(ExpressionVariables.standard(doc, "Missing_1").isEmpty());
    }

    @Test
    void activitiListsItsEngineVariablesInTheirScope() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        ITargetRuntime activiti = runtime(ActivitiTargetRuntime.ID);

        List<ExpressionVariable> start = activiti.getExpressionVariables(doc, "Start_1");
        assertEquals("Start event", find(start, "initiator").source());
        assertEquals("Form properties", find(start, "orderId").source());
        assertFalse(names(start).contains("authenticatedUserId"), "Not an engine expression variable");
        assertFalse(names(start).contains("task"), "A start event has no task variable");

        List<ExpressionVariable> service = activiti.getExpressionVariables(doc, "Svc_1");
        assertEquals("Results", find(service, "score").source());
        assertEquals("Results", find(service, "scriptOut").source());
        assertEquals("Engine", find(service, "execution").source());
        assertFalse(names(service).contains("task"), "Only user tasks see the task variable");
        assertFalse(names(service).contains("nrOfInstances"), "Multi-instance built-ins exist only inside the scope");

        List<ExpressionVariable> multi = activiti.getExpressionVariables(doc, "User_Multi");
        assertEquals("Multi-instance", find(multi, "item").source());
        assertEquals("Multi-instance", find(multi, "idx").source());
        for (String builtin : List.of("nrOfInstances", "nrOfActiveInstances", "nrOfCompletedInstances", "loopCounter")) {
            assertEquals("Multi-instance", find(multi, builtin).source(), builtin);
        }
        assertEquals("Built-in", find(multi, "task").type());

        assertFalse(names(activiti.getExpressionVariables(doc, "Start_1")).contains("reviewTask"),
                "Flowable-only task variables are not offered for Activiti");
        assertTrue(activiti.getExpressionVariables(doc, "Missing_1").isEmpty());
    }

    @Test
    void flowableAddsTaskVariablesAndSharesTheActivitiFamilyVariables() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        ITargetRuntime flowable = runtime(FlowableTargetRuntime.ID);

        List<ExpressionVariable> task = flowable.getExpressionVariables(doc, "User_1");
        assertEquals("Task", find(task, "reviewTask").source());
        assertEquals("Task", find(task, "reviewer").source());
        assertEquals("Built-in", find(task, "task").type());
        assertEquals("Results", find(flowable.getExpressionVariables(doc, "Svc_1"), "score").source());
        assertEquals("Form properties", find(flowable.getExpressionVariables(doc, "Start_1"), "orderId").source());
    }

    @Test
    void jbpmAddsTheKnowledgeContext() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        ITargetRuntime jbpm = runtime(JbpmTargetRuntime.ID);

        List<ExpressionVariable> vars = jbpm.getExpressionVariables(doc, "Svc_1");
        assertEquals("Engine", find(vars, "kcontext").source());
        assertEquals(List.of("kcontext"), names(vars));
    }

    @Test
    void genericRuntimeAddsNoEngineVariables() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        assertTrue(new GenericBpmnRuntime().getExpressionVariables(doc, "Svc_1").isEmpty());
    }

    @Test
    void namesAreUniquePerRuntime() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        for (ITargetRuntime runtime : RuntimeRegistry.getInstance().getAllRuntimes()) {
            for (String id : List.of("Start_1", "Svc_1", "User_1", "User_Multi")) {
                List<String> names = names(runtime.getExpressionVariables(doc, id));
                assertEquals(Set.copyOf(names).size(), names.size(),
                        runtime.getId() + " lists a duplicate variable for " + id + ": " + names);
            }
        }
    }
}
