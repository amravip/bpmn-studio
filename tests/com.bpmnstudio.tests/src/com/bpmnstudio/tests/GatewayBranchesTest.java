package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Gateway branch rules (validator) and the gateway, boundary and error reference sections that show them.
 */
public class GatewayBranchesTest {

    private static final String DOC = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_G">
              <bpmn2:error id="Err_1" errorCode="E1" name="Payment failed"/>
              <bpmn2:process id="P1" isExecutable="true">
                <bpmn2:startEvent id="Start"/>
                <bpmn2:exclusiveGateway id="Gw" default="Flow_No"/>
                <bpmn2:task id="Ship" name="Ship order"/>
                <bpmn2:task id="Cancel"/>
                <bpmn2:endEvent id="End"/>
                <bpmn2:boundaryEvent id="Bnd" attachedToRef="Ship" cancelActivity="false">
                  <bpmn2:errorEventDefinition id="ED_1" errorRef="Err_1"/>
                </bpmn2:boundaryEvent>
                <bpmn2:sequenceFlow id="Flow_Yes" name="Yes" sourceRef="Gw" targetRef="Ship">
                  <bpmn2:conditionExpression>${approved}</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_No" sourceRef="Gw" targetRef="Cancel"/>
                <bpmn2:sequenceFlow id="Flow_3" sourceRef="Start" targetRef="Gw"/>
                <bpmn2:sequenceFlow id="Flow_4" sourceRef="Ship" targetRef="End"/>
                <bpmn2:sequenceFlow id="Flow_5" sourceRef="Cancel" targetRef="End"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static List<ValidationIssue> issues(String xml, String ruleId) throws Exception {
        return new CoreBpmnValidator().validate(BpmnDocument.fromString(xml)).stream()
                .filter(i -> ruleId.equals(i.ruleId())).toList();
    }

    private static String gateway(String gatewayType, String gatewayAttrs, String flows) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_V">
                  <bpmn2:process id="P1" isExecutable="true">
                    <bpmn2:startEvent id="Start"/>
                    <bpmn2:%s id="Gw" %s/>
                    <bpmn2:task id="A"/>
                    <bpmn2:task id="B"/>
                    <bpmn2:sequenceFlow id="F_in" sourceRef="Start" targetRef="Gw"/>
                    %s
                  </bpmn2:process>
                </bpmn2:definitions>
                """.formatted(gatewayType, gatewayAttrs, flows);
    }

    private static String flow(String id, String target, String condition) {
        return "<bpmn2:sequenceFlow id=\"" + id + "\" sourceRef=\"Gw\" targetRef=\"" + target + "\">"
                + (condition == null ? "" : "<bpmn2:conditionExpression>" + condition
                + "</bpmn2:conditionExpression>") + "</bpmn2:sequenceFlow>";
    }

    @Test
    void conditionOnDefaultFlowIsWarned() throws Exception {
        String xml = gateway("exclusiveGateway", "default=\"F_b\"",
                flow("F_a", "A", "${x}") + flow("F_b", "B", "${y}"));
        List<ValidationIssue> found = issues(xml, "core.gateway.defaultHasCondition");
        assertEquals(1, found.size());
        assertEquals(ValidationSeverity.WARNING, found.get(0).severity());
        assertEquals("F_b", found.get(0).elementId());
        assertEquals("Sequence flow 'F_b' is the default flow of 'Gw' and also has a condition. The engine ignores"
                + " the condition on the default flow.", found.get(0).message());
    }

    @Test
    void conditionOnParallelBranchIsWarnedAndEventBasedUsesItsOwnWording() throws Exception {
        String parallel = gateway("parallelGateway", "", flow("F_a", "A", "${x}") + flow("F_b", "B", null));
        List<ValidationIssue> found = issues(parallel, "core.gateway.conditionIgnored");
        assertEquals(1, found.size());
        assertEquals("F_a", found.get(0).elementId());
        assertEquals("Sequence flow 'F_a' leaves parallel gateway 'Gw', which ignores conditions. Remove the condition,"
                + " or use an exclusive or inclusive gateway.", found.get(0).message());

        String eventBased = gateway("eventBasedGateway", "", flow("F_a", "A", "${x}"));
        List<ValidationIssue> ev = issues(eventBased, "core.gateway.conditionIgnored");
        assertEquals(1, ev.size());
        assertTrue(ev.get(0).message().contains("leaves event-based gateway 'Gw'"), ev.get(0).message());
    }

    @Test
    void exclusiveGatewayWithoutDefaultIsInfoWhenEveryBranchIsConditioned() throws Exception {
        String xml = gateway("exclusiveGateway", "", flow("F_a", "A", "${x}") + flow("F_b", "B", "${y}"));
        List<ValidationIssue> found = issues(xml, "core.gateway.noDefault");
        assertEquals(1, found.size());
        assertEquals(ValidationSeverity.INFO, found.get(0).severity());
        assertEquals("Exclusive gateway 'Gw' has no default flow. If no condition is true at run time, the engine"
                + " throws an error.", found.get(0).message());
    }

    @Test
    void noDefaultInfoIsNotRaisedWhenABranchIsUnconditionedOrADefaultExists() throws Exception {
        String unconditioned = gateway("exclusiveGateway", "", flow("F_a", "A", "${x}") + flow("F_b", "B", null));
        assertTrue(issues(unconditioned, "core.gateway.noDefault").isEmpty());
        String withDefault = gateway("exclusiveGateway", "default=\"F_b\"",
                flow("F_a", "A", "${x}") + flow("F_b", "B", null));
        assertTrue(issues(withDefault, "core.gateway.noDefault").isEmpty());
    }

    @Test
    void branchSectionFieldsAreLabelledByTargetAndEditTheFlowCondition() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(DOC);
        List<PropertySection> sections = BpmnPropertySections.forElement(doc, "Gw");
        PropertySection branches = sections.stream().filter(s -> "branches".equals(s.id())).findFirst().orElseThrow();
        assertEquals(List.of("To Ship order", "To Cancel"), branches.fields().stream()
                .map(PropertyField::label).toList());

        PropertyField.TextField yes = (PropertyField.TextField) branches.fields().get(0);
        assertEquals("Condition for flow 'Yes' (Flow_Yes) to Ship order. The gateway takes the first flow whose"
                + " condition is true. Give every flow a condition except the default flow. Example: `${amount > 1000}`.",
                yes.tooltip());
        assertEquals("${approved}", yes.value().get());

        CommandStack stack = new CommandStack();
        stack.execute(yes.setter().apply("${approved && amount > 10}"));
        assertEquals("${approved && amount > 10}",
                ((PropertyField.TextField) branchField(doc, "To Ship order")).value().get());
        stack.undo();
        assertEquals("${approved}", ((PropertyField.TextField) branchField(doc, "To Ship order")).value().get());
    }

    @Test
    void defaultFlowComboUsesTargetNameAndFlowName() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(DOC);
        PropertyField.ChoiceField def = (PropertyField.ChoiceField) BpmnPropertySections.forElement(doc, "Gw")
                .stream().filter(s -> "gateway".equals(s.id())).findFirst().orElseThrow().fields().stream()
                .filter(f -> "Default flow".equals(f.label())).findFirst().orElseThrow();
        assertEquals("To Ship order (Yes)", def.choices().get(1).label());
        assertEquals("To Cancel (Flow_No)", def.choices().get(2).label());
    }

    @Test
    void boundaryEventUsesInterruptingLabelAndNamedAttachment() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(DOC);
        List<PropertySection> sections = BpmnPropertySections.forElement(doc, "Bnd");
        PropertySection boundary = sections.stream().filter(s -> "boundary".equals(s.id())).findFirst().orElseThrow();
        PropertyField.BooleanField interrupting = (PropertyField.BooleanField) boundary.fields().get(0);
        assertEquals("Interrupting", interrupting.label());
        assertEquals("When the event fires, the attached activity is cancelled (default). Clear it for a"
                + " non-interrupting event, which starts a parallel path and leaves the activity running. Written as"
                + " cancelActivity.", interrupting.tooltip());
        assertEquals(Boolean.FALSE, interrupting.value().get());
        assertEquals("Attached to", boundary.fields().get(1).label());
        assertEquals("Ship order (Ship)", ((PropertyField.TextField) boundary.fields().get(1)).value().get());
    }

    @Test
    void catchingErrorReferenceNamesTheEmptyChoiceAndThrowingOneKeepsNone() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(DOC);
        PropertyField.ReferenceField catching = (PropertyField.ReferenceField) BpmnPropertySections
                .forElement(doc, "Bnd").stream().filter(s -> "error".equals(s.id())).findFirst().orElseThrow()
                .fields().get(0);
        assertEquals("(any error)", catching.emptyLabel());
        assertTrue(catching.tooltip().endsWith("With no error selected, this event catches every error."));

        String throwing = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_T">
                  <bpmn2:error id="Err_1" errorCode="E1"/>
                  <bpmn2:process id="P1" isExecutable="true">
                    <bpmn2:endEvent id="End"><bpmn2:errorEventDefinition id="ED_2" errorRef="Err_1"/></bpmn2:endEvent>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        PropertyField.ReferenceField thrown = (PropertyField.ReferenceField) BpmnPropertySections
                .forElement(BpmnDocument.fromString(throwing), "End").stream()
                .filter(s -> "error".equals(s.id())).findFirst().orElseThrow().fields().get(0);
        assertNull(thrown.emptyLabel());
    }

    @Test
    void complexGatewayHasActivationConditionAndBranches() throws Exception {
        String xml = gateway("complexGateway", "default=\"F_b\"",
                flow("F_a", "A", "${x}") + flow("F_b", "B", null));
        BpmnDocument doc = BpmnDocument.fromString(xml);
        PropertySection gw = BpmnPropertySections.forElement(doc, "Gw").stream()
                .filter(s -> "gateway".equals(s.id())).findFirst().orElseThrow();
        PropertyField activation = gw.fields().stream()
                .filter(f -> "Activation condition".equals(f.label())).findFirst().orElseThrow();
        assertEquals("", ((PropertyField.TextField) activation).value().get());
        new CommandStack().execute(((PropertyField.TextField) activation).setter().apply("${done}"));
        assertTrue(doc.toXmlString().contains("<bpmn2:activationCondition"), "activation condition written");
        assertTrue(BpmnPropertySections.forElement(doc, "Gw").stream().anyMatch(s -> "branches".equals(s.id())));
    }

    private static PropertyField branchField(BpmnDocument doc, String label) {
        Optional<PropertyField> found = BpmnPropertySections.forElement(doc, "Gw").stream()
                .filter(s -> "branches".equals(s.id())).flatMap(s -> s.fields().stream())
                .filter(f -> f.label().equals(label)).findFirst();
        return found.orElseThrow();
    }
}
