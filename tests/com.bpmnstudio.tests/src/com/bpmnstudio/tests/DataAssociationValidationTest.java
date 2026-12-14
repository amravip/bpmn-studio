package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataMappings;
import com.bpmnstudio.core.properties.DataMappings.Input;
import com.bpmnstudio.core.properties.DataMappings.MappingKind;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * Data association validation: the core dangling-reference error, and the jBPM quick fix that declares a dangling
 * variable reference.
 */
public class DataAssociationValidationTest {

    private static final String DANGLING = "core.dataAssociation.danglingReference";

    /** A task whose input reads the variable "amount", which the process does not declare. */
    private static final String UNDECLARED_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                xmlns:drools="http://www.jboss.org/drools" id="Defs" targetNamespace="http://www.jboss.org/drools">
              <bpmn2:process id="P" drools:packageName="com.acme" isExecutable="true">
                <bpmn2:property id="status" name="status"/>
                <bpmn2:serviceTask id="Task_1" name="Work">
                  <bpmn2:ioSpecification id="io">
                    <bpmn2:dataInput id="Task_1_amountInput" name="Amount"/>
                    <bpmn2:inputSet id="is">
                      <bpmn2:dataInputRefs>Task_1_amountInput</bpmn2:dataInputRefs>
                    </bpmn2:inputSet>
                    <bpmn2:outputSet id="os"/>
                  </bpmn2:ioSpecification>
                  <bpmn2:dataInputAssociation id="dia">
                    <bpmn2:sourceRef>amount</bpmn2:sourceRef>
                    <bpmn2:targetRef>Task_1_amountInput</bpmn2:targetRef>
                  </bpmn2:dataInputAssociation>
                </bpmn2:serviceTask>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    @Test
    void associationTargetThatDoesNotExistIsAnError() throws Exception {
        String xml = declareAmount(UNDECLARED_FIXTURE)
                .replace("<bpmn2:targetRef>Task_1_amountInput</bpmn2:targetRef>",
                        "<bpmn2:targetRef>Task_1_missingInput</bpmn2:targetRef>");
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(BpmnDocument.fromString(xml));
        ValidationIssue issue = find(issues, DANGLING);
        assertEquals(ValidationSeverity.ERROR, issue.severity());
        assertEquals("Task_1", issue.elementId());
        assertTrue(issue.message().contains("Task_1_missingInput"), issue.message());
        assertTrue(issue.message().contains("in dataInputAssociation targetRef"), issue.message());
    }

    @Test
    void mappingsWrittenByCoreAreNotDangling() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(UNDECLARED_FIXTURE);
        new CommandStack().execute(DataMappings.write(doc, "Task_1",
                List.of(new Input("Amount", "Integer", MappingKind.VARIABLE, "amount", "", -1)), List.of()));
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(doc);
        assertTrue(issues.stream().noneMatch(i -> DANGLING.equals(i.ruleId())),
                "a mapping written by the core has no dangling reference: " + issues);
    }

    @Test
    void danglingVariableReferenceOffersTheDeclareFixInOneUndoStep() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(UNDECLARED_FIXTURE);
        ValidationIssue error = find(new CoreBpmnValidator().validate(doc), DANGLING);
        assertEquals(ValidationSeverity.ERROR, error.severity());
        assertEquals("Task_1", error.elementId());

        // The marker path rebuilds the issue from rule, element and message only; the fix must still work.
        ValidationIssue fromMarker = new ValidationIssue(error.ruleId(), error.severity(), error.category(),
                error.elementId(), error.message(), null);
        List<IQuickFix> fixes = new JbpmTargetRuntime().getQuickFixes(fromMarker);
        assertEquals(1, fixes.size());
        assertEquals("Declare process variable 'amount'", fixes.get(0).getLabel());

        CommandStack stack = new CommandStack();
        ICommand fix = fixes.get(0).createCommand(doc, fromMarker);
        stack.execute(fix);
        assertNotNull(doc.findElementById("amount"), "the variable is declared on the process");
        assertEquals("status", doc.findElementById("status").getAttribute("id"), "existing variables are kept");
        assertTrue(new CoreBpmnValidator().validate(doc).stream().noneMatch(i -> DANGLING.equals(i.ruleId())),
                "the declared variable resolves the reference");

        stack.undo();
        assertNull(doc.findElementById("amount"), "one undo removes the declaration");
        assertNotNull(doc.findElementById("status"));
    }

    @Test
    void dataOutputTargetVariableIsOfferedTheFixToo() throws Exception {
        String xml = UNDECLARED_FIXTURE
                .replace("<bpmn2:dataInputAssociation id=\"dia\">", "<bpmn2:dataOutputAssociation id=\"doa\">")
                .replace("</bpmn2:dataInputAssociation>", "</bpmn2:dataOutputAssociation>")
                .replace("<bpmn2:sourceRef>amount</bpmn2:sourceRef>",
                        "<bpmn2:sourceRef>Task_1_amountInput</bpmn2:sourceRef>")
                .replace("<bpmn2:targetRef>Task_1_amountInput</bpmn2:targetRef>",
                        "<bpmn2:targetRef>amount</bpmn2:targetRef>");
        ValidationIssue error = find(new CoreBpmnValidator().validate(BpmnDocument.fromString(xml)), DANGLING);
        assertTrue(error.message().contains("'amount' in dataOutputAssociation targetRef"), error.message());
        List<IQuickFix> fixes = new JbpmTargetRuntime().getQuickFixes(error);
        assertEquals(1, fixes.size());
        assertEquals("Declare process variable 'amount'", fixes.get(0).getLabel());
    }

    @Test
    void elementReferencesAreNotOfferedAFix() throws Exception {
        String xml = declareAmount(UNDECLARED_FIXTURE)
                .replace("<bpmn2:targetRef>Task_1_amountInput</bpmn2:targetRef>",
                        "<bpmn2:targetRef>Task_1_missingInput</bpmn2:targetRef>");
        ValidationIssue error = find(new CoreBpmnValidator().validate(BpmnDocument.fromString(xml)), DANGLING);
        assertTrue(error.message().contains("Task_1_missingInput"), error.message());
        assertTrue(new JbpmTargetRuntime().getQuickFixes(error).isEmpty(),
                "a dangling element reference is not a variable, so it gets no declare fix");
    }

    @Test
    void quickFixIsNotOfferedForOtherRules() {
        ValidationIssue other = new ValidationIssue("jbpm.process.missingPackageName", ValidationSeverity.WARNING,
                ValidationCategory.RUNTIME, "P", "message 'x'", null);
        assertTrue(new JbpmTargetRuntime().getQuickFixes(other).stream()
                .noneMatch(f -> f.getId().startsWith("jbpm.fix.declareVariable")));
    }

    /** The fixture with the variable "amount" declared, so only other references can dangle. */
    private static String declareAmount(String xml) {
        return xml.replace("<bpmn2:property id=\"status\" name=\"status\"/>",
                "<bpmn2:property id=\"status\" name=\"status\"/>\n                <bpmn2:property id=\"amount\" name=\"amount\"/>");
    }

    private static ValidationIssue find(List<ValidationIssue> issues, String ruleId) {
        return issues.stream().filter(i -> ruleId.equals(i.ruleId())).findFirst()
                .orElseThrow(() -> new AssertionError("no " + ruleId + " in " + issues));
    }
}
