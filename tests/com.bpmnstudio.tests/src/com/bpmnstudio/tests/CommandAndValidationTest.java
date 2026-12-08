package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.command.SetDocumentationCommand;
import com.bpmnstudio.core.command.SetFlowConditionCommand;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.template.BpmnTemplates;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Verifies FR-02/FR-05 (undoable commands, reference-aware ID rename),
 * FR-03/FR-06 (core BPMN 2.0 semantic validator), templates, and explicit layout repair.
 */
public class CommandAndValidationTest {

    @Test
    void undoTopIdentifiesTheHistoryPositionSoASavePointCanBeCompared() {
        CommandStack stack = new CommandStack();
        assertNull(stack.getUndoTop());
        ICommand first = new NoopCommand();
        ICommand second = new NoopCommand();
        stack.execute(first);
        assertSame(first, stack.getUndoTop());
        stack.execute(second);
        stack.undo();
        assertSame(first, stack.getUndoTop());
        stack.redo();
        assertSame(second, stack.getUndoTop());
        stack.undo();
        stack.undo();
        assertNull(stack.getUndoTop());
    }

    private static final class NoopCommand implements ICommand {
        @Override
        public String getLabel() {
            return "noop";
        }

        @Override
        public void execute() {
        }

        @Override
        public void undo() {
        }
    }

    @Test
    void starterTemplatesAreValidAndErrorFree() throws Exception {
        CoreBpmnValidator validator = new CoreBpmnValidator();
        for (BpmnTemplates.TemplateType type : BpmnTemplates.TemplateType.values()) {
            String xml = BpmnTemplates.create(type, "OrderFlow", "Order Flow", true, "http://example.org/bpmn");
            BpmnDocument doc = BpmnDocument.fromString(xml);
            List<ValidationIssue> issues = validator.validate(doc);
            long errors = issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count();
            assertEquals(0, errors, "Template " + type + " should have zero validation errors: " + issues);
            assertTrue(doc.hasDiagramInterchange(), "Template " + type + " must include BPMNDI");
        }
    }

    @Test
    void undoRedoAndReferenceAwareIdRenameWorkCleanly() throws Exception {
        String xml = BpmnTemplates.create(
                BpmnTemplates.TemplateType.SIMPLE_WORKFLOW, "Proc1", "Proc 1", true, null);
        BpmnDocument doc = BpmnDocument.fromString(xml);
        CommandStack stack = new CommandStack();

        // Rename Task_1 -> ReviewTask and verify sourceRef, targetRef, bpmnElement all update
        RenameIdCommand rename = new RenameIdCommand(doc, "Task_1", "ReviewTask");
        stack.execute(rename);
        assertNull(doc.findElementById("Task_1"));
        assertNotNull(doc.findElementById("ReviewTask"));
        assertEquals("ReviewTask", doc.findElementById("Flow_1").getAttribute("targetRef"));
        assertEquals("ReviewTask", doc.findElementById("Flow_2").getAttribute("sourceRef"));
        assertEquals("ReviewTask", doc.findElementById("Shape_Task_1").getAttribute("bpmnElement"));
        assertTrue(rename.getUpdatedReferenceCount() >= 3);

        // Undo rename
        stack.undo();
        assertNotNull(doc.findElementById("Task_1"));
        assertEquals("Task_1", doc.findElementById("Flow_1").getAttribute("targetRef"));

        // Redo rename + condition expression + documentation
        stack.redo();
        stack.execute(new SetFlowConditionCommand(doc, "Flow_1", "approved == true", "http://www.java.com/java"));
        stack.execute(new SetDocumentationCommand(doc, "ReviewTask", "Manual review step"));
        stack.execute(new SetAttributeCommand(doc, "ReviewTask", "name", "Review Application"));

        String out = doc.toXmlString();
        assertTrue(out.contains("<![CDATA[approved == true]]>"));
        assertTrue(out.contains("Manual review step"));
        assertEquals("Review Application", doc.findElementById("ReviewTask").getAttribute("name"));

        // Undo attribute edit
        stack.undo();
        assertEquals("Process Task", doc.findElementById("ReviewTask").getAttribute("name"));
    }

    @Test
    void coreValidatorDetectsSemanticErrorsAndMissingDi() throws Exception {
        String brokenBpmn = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Err">
                  <bpmn2:process id="P1" isExecutable="true">
                    <bpmn2:startEvent id="Start_1"/>
                    <bpmn2:endEvent id="End_1"/>
                    <bpmn2:exclusiveGateway id="Gw_1" default="NonExistentFlow"/>
                    <bpmn2:task id="Dup_1" name="First"/>
                    <bpmn2:task id="Dup_1" name="Duplicate"/>
                    <bpmn2:sequenceFlow id="F_BadStart" sourceRef="End_1" targetRef="Start_1"/>
                    <bpmn2:sequenceFlow id="F_Dangling" sourceRef="Gw_1" targetRef="MissingNode"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(brokenBpmn);
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(doc);

        assertTrue(issues.stream().anyMatch(i -> "core.id.duplicate".equals(i.ruleId())));
        assertTrue(issues.stream().anyMatch(i -> "core.endEvent.outgoingFlow".equals(i.ruleId())));
        assertTrue(issues.stream().anyMatch(i -> "core.startEvent.incomingFlow".equals(i.ruleId())));
        assertTrue(issues.stream().anyMatch(i -> "core.sequenceFlow.unresolvedTarget".equals(i.ruleId())));
        assertTrue(issues.stream().anyMatch(i -> "core.gateway.invalidDefaultFlow".equals(i.ruleId())));
        assertTrue(issues.stream().anyMatch(i -> "core.di.missingDiagram".equals(i.ruleId())));
    }

    @Test
    void explicitLayoutGeneratorRepairsMissingDiWithoutLosingSemantics() throws Exception {
        String noDi = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_NoDi">
                  <bpmn2:process id="P_NoDi" isExecutable="true">
                    <bpmn2:startEvent id="S1"/>
                    <bpmn2:serviceTask id="T1" name="Compute"/>
                    <bpmn2:endEvent id="E1"/>
                    <bpmn2:sequenceFlow id="F1" sourceRef="S1" targetRef="T1"/>
                    <bpmn2:sequenceFlow id="F2" sourceRef="T1" targetRef="E1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(noDi);
        assertFalse(doc.hasDiagramInterchange(), "Must NOT generate DI automatically on open");

        int created = DiagramLayoutGenerator.generateMissingDi(doc);
        assertEquals(5, created, "Should generate 3 shapes + 2 edges");
        assertTrue(doc.hasDiagramInterchange());
        Element t1 = doc.findElementById("T1");
        assertEquals("Compute", t1.getAttribute("name"));
    }

    @Test
    void offlineOmgXsdSchemaValidatorAcceptsValidTemplatesAndCatchesSchemaViolations() throws Exception {
        BpmnSchemaValidator schemaValidator = new BpmnSchemaValidator();

        for (BpmnTemplates.TemplateType type : BpmnTemplates.TemplateType.values()) {
            String xml = BpmnTemplates.create(type, "XsdCheck", "XSD Check", true, "http://example.org/bpmn");
            BpmnDocument doc = BpmnDocument.fromString(xml);
            List<ValidationIssue> issues = schemaValidator.validate(doc);
            long errors = issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count();
            assertEquals(0, errors, "Valid OMG BPMN template " + type + " must pass bundled XSD validation: " + issues);
        }

        // Invalid BPMN XML missing required targetNamespace and using illegal element inside <process>
        String invalidSchemaXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Bad">
                  <bpmn2:process id="P_Bad">
                    <bpmn2:notARealBpmnElement id="X1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument badDoc = BpmnDocument.fromString(invalidSchemaXml);
        List<ValidationIssue> badIssues = schemaValidator.validate(badDoc);
        assertTrue(badIssues.stream().anyMatch(i -> i.category() == ValidationCategory.BPMN_SCHEMA
                        && i.severity() == ValidationSeverity.ERROR),
                "Bundled OMG BPMN 2.0.2 XSD validator must report schema violations: " + badIssues);
    }
}
