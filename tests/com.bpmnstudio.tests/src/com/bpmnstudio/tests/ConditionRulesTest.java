package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.w3c.dom.CDATASection;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.activitifamily.ActivitiDialect;
import com.bpmnstudio.runtime.activitifamily.ActivitiFamilyRuntime;
import com.bpmnstudio.runtime.api.IQuickFix;

/** Activiti/Flowable condition rules: the notExpression warning, unbalanced braces and the wrap quick fix. */
public class ConditionRulesTest {

    private static final ActivitiDialect D = ActivitiDialect.ACTIVITI;
    private static final String RULE = D.preferredPrefix() + ".condition.notExpression";
    private static final String UNBALANCED = D.preferredPrefix() + ".expression.unbalanced";

    private static String flowXml(String flowAttributes, String condition) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_C">
                  <bpmn2:process id="P1" isExecutable="true">
                    <bpmn2:exclusiveGateway id="Gw_1"/>
                    <bpmn2:sequenceFlow id="Flow_3" sourceRef="Gw_1" targetRef="Gw_1" %s>
                      %s
                    </bpmn2:sequenceFlow>
                  </bpmn2:process>
                </bpmn2:definitions>
                """.formatted(flowAttributes, condition);
    }

    private static List<ValidationIssue> validate(BpmnDocument doc) {
        List<ValidationIssue> out = new ArrayList<>();
        for (var validator : ActivitiFamilyRuntime.validators(D)) {
            out.addAll(validator.validate(doc));
        }
        return out;
    }

    private static List<ValidationIssue> rule(List<ValidationIssue> issues, String ruleId) {
        return issues.stream().filter(i -> ruleId.equals(i.ruleId())).toList();
    }

    @Test
    void plainConditionIsFlaggedWithTheWrappedFormInTheMessage() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression>amount &gt; 100</bpmn2:conditionExpression>"));
        List<ValidationIssue> found = rule(validate(doc), RULE);
        assertEquals(1, found.size());
        assertEquals("Flow_3", found.get(0).elementId());
        assertEquals("Condition 'amount > 100' on sequence flow 'Flow_3' is not an expression. Activiti and Flowable"
                + " evaluate conditions as ${...}, so this one is never true. Use ${amount > 100}.",
                found.get(0).message());
    }

    @Test
    void wrappedConditionAndLanguageAttributeAreNotFlagged() throws Exception {
        BpmnDocument wrapped = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression>${amount &gt; 100}</bpmn2:conditionExpression>"));
        assertTrue(rule(validate(wrapped), RULE).isEmpty());

        BpmnDocument language = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression language=\"javascript\">amount &gt; 100</bpmn2:conditionExpression>"));
        assertTrue(rule(validate(language), RULE).isEmpty());
    }

    @Test
    void unbalancedConditionBracesAreAnError() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression>${amount &gt; 100</bpmn2:conditionExpression>"));
        List<ValidationIssue> found = rule(validate(doc), UNBALANCED);
        assertEquals(1, found.size());
        assertEquals(com.bpmnstudio.core.validation.ValidationSeverity.ERROR, found.get(0).severity());
        assertTrue(rule(validate(doc), RULE).isEmpty());
    }

    @Test
    void wrapQuickFixRewritesTheConditionAndUndoesCleanly() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression>amount &gt; 100</bpmn2:conditionExpression>"));
        ValidationIssue issue = rule(validate(doc), RULE).get(0);
        List<IQuickFix> fixes = ActivitiFamilyRuntime.quickFixes(issue, D);
        assertEquals(1, fixes.size());
        assertEquals("Wrap in ${...}", fixes.get(0).getLabel());

        var command = fixes.get(0).createCommand(doc, issue);
        command.execute();
        assertEquals("${amount > 100}", condition(doc).getTextContent());
        assertTrue(rule(validate(doc), RULE).isEmpty());

        command.undo();
        assertEquals("amount > 100", condition(doc).getTextContent());
    }

    @Test
    void wrapQuickFixKeepsCdata() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(flowXml("",
                "<bpmn2:conditionExpression><![CDATA[amount > 100]]></bpmn2:conditionExpression>"));
        ValidationIssue issue = rule(validate(doc), RULE).get(0);
        fixOf(issue).createCommand(doc, issue).execute();

        Element cond = condition(doc);
        boolean cdata = false;
        for (Node c = cond.getFirstChild(); c != null; c = c.getNextSibling()) {
            cdata |= c instanceof CDATASection;
        }
        assertTrue(cdata, "CDATA must be kept");
        assertEquals("${amount > 100}", cond.getTextContent());
    }

    private static IQuickFix fixOf(ValidationIssue issue) {
        return ActivitiFamilyRuntime.quickFixes(issue, D).get(0);
    }

    private static Element condition(BpmnDocument doc) {
        Element flow = doc.findElementById("Flow_3");
        for (Node c = flow.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && "conditionExpression".equals(e.getLocalName())) {
                return e;
            }
        }
        throw new AssertionError("no conditionExpression");
    }
}
