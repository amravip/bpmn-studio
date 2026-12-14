package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * Which fields accept an expression (and so get the expression marker and the Edit button), and which condition
 * languages each runtime suggests for the "Condition language" fields.
 */
public class ExpressionFieldsAndLanguagesTest {

    static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:activiti="http://activiti.org/bpmn"
                               xmlns:flowable="http://flowable.org/bpmn"
                               id="Definitions_1" targetNamespace="http://example.org/expr">
              <bpmn2:process id="Process_1" name="Orders" isExecutable="true">
                <bpmn2:startEvent id="Start_1" name="Start"/>
                <bpmn2:userTask id="Review" name="Review" activiti:assignee="alice" flowable:assignee="alice"/>
                <bpmn2:userTask id="Each" name="Each">
                  <bpmn2:multiInstanceLoopCharacteristics isSequential="false">
                    <bpmn2:inputDataItem id="In_1" name="items"/>
                  </bpmn2:multiInstanceLoopCharacteristics>
                </bpmn2:userTask>
                <bpmn2:serviceTask id="Loop" name="Loop">
                  <bpmn2:standardLoopCharacteristics/>
                </bpmn2:serviceTask>
                <bpmn2:endEvent id="End_1" name="End"/>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Review"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Review" targetRef="End_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static final List<String> ACTIVITI_LANGUAGES = List.of("groovy", "javascript", "juel");
    private static final List<String> JBPM_LANGUAGES = List.of("http://www.mvel.org/2.0", "http://www.java.com/java");

    private static ITargetRuntime runtime(String id) {
        return RuntimeRegistry.getInstance().findById(id).orElseThrow();
    }

    private static List<PropertyField> fields(List<PropertySection> sections) {
        return sections.stream().flatMap(s -> s.fields().stream()).toList();
    }

    private static TextField text(List<PropertyField> fields, String label) {
        return fields.stream()
                .filter(f -> f instanceof TextField t && label.equals(t.label()))
                .map(TextField.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No text field labelled " + label));
    }

    private static List<String> expressionLabels(List<PropertyField> fields) {
        return fields.stream()
                .filter(f -> f instanceof TextField t && t.hints().expression())
                .map(f -> ((TextField) f).label())
                .toList();
    }

    @Test
    void coreConditionFieldsAcceptExpressions() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<PropertyField> flow = fields(BpmnPropertySections.forElement(doc, "Flow_1"));
        assertTrue(expressionLabels(flow).contains("Condition"), "sequence flow Condition is an expression");
        assertFalse(text(flow, "Condition language").hints().expression(), "language names are not expressions");

        List<PropertyField> loop = fields(BpmnPropertySections.forElement(doc, "Loop"));
        assertTrue(expressionLabels(loop).contains("Loop condition"));

        List<PropertyField> mi = fields(BpmnPropertySections.forElement(doc, "Each"));
        assertTrue(expressionLabels(mi).contains("Completion condition"));
    }

    @Test
    void activitiAndFlowableTaskFieldsAcceptExpressions() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        for (String id : List.of(ActivitiTargetRuntime.ID, FlowableTargetRuntime.ID)) {
            List<String> labels = expressionLabels(fields(runtime(id).getPropertySections(doc, "Review")));
            for (String expected : List.of("Assignee", "Priority", "Due date", "Skip expression")) {
                assertTrue(labels.contains(expected), id + " expression labels " + labels + " lack " + expected);
            }
        }
    }

    @Test
    void activitiMultiInstanceCollectionAcceptsExpressions() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<String> labels = expressionLabels(fields(runtime(ActivitiTargetRuntime.ID)
                .getPropertySections(doc, "Each")));
        assertTrue(labels.contains("Collection"), "Collection is an expression, got " + labels);
    }

    @Test
    void conditionLanguageFieldIsEditableAndSuggestsTheRuntimeLanguages() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);

        TextField activiti = text(fields(BpmnPropertySections.forElement(doc, "Flow_1",
                runtime(ActivitiTargetRuntime.ID).getConditionLanguages())), "Condition language");
        assertEquals(ACTIVITI_LANGUAGES, activiti.hints().suggestions());
        assertTrue(activiti.hints().suggestions().containsAll(List.of("groovy", "javascript", "juel")));

        TextField jbpm = text(fields(BpmnPropertySections.forElement(doc, "Flow_1",
                runtime(JbpmTargetRuntime.ID).getConditionLanguages())), "Condition language");
        assertEquals(JBPM_LANGUAGES, jbpm.hints().suggestions());

        TextField generic = text(fields(BpmnPropertySections.forElement(doc, "Flow_1")), "Condition language");
        assertTrue(generic.hints().suggestions().isEmpty(), "Generic runtime suggests no languages");
    }

    @Test
    void runtimesDeclareTheirConditionLanguages() {
        assertEquals(ACTIVITI_LANGUAGES, runtime(ActivitiTargetRuntime.ID).getConditionLanguages());
        assertEquals(ACTIVITI_LANGUAGES, runtime(FlowableTargetRuntime.ID).getConditionLanguages());
        assertEquals(JBPM_LANGUAGES, runtime(JbpmTargetRuntime.ID).getConditionLanguages());
        assertTrue(new GenericBpmnRuntime().getConditionLanguages().isEmpty());
    }
}
