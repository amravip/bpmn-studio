package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/**
 * Enforces the field help rule (docs/UX-GUIDELINES.md): every field, table column and runtime property descriptor of
 * every registered runtime has help text of at least 40 characters, and every expression field or expression column
 * shows an "Example:". The fixture contains one element of each type that has property sections, so a new field
 * without help fails this test.
 */
public class PropertyFieldHelpTest {

    /** Minimum length of a help text. Button labels with a tooltip (actions) are exempt. */
    static final int MIN_HELP = 40;
    static final String EXAMPLE = "Example:";

    /** One of each element type with property sections: events of every kind, tasks, gateways, flows, loops. */
    static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:activiti="http://activiti.org/bpmn"
                               xmlns:flowable="http://flowable.org/bpmn"
                               xmlns:drools="http://www.jboss.org/drools"
                               id="Definitions_1" targetNamespace="http://example.org/help">
              <bpmn2:message id="Msg_1" name="OrderShipped"/>
              <bpmn2:signal id="Sig_1" name="PriceChanged"/>
              <bpmn2:error id="Err_1" name="Rejected" errorCode="ORDER_REJECTED"/>
              <bpmn2:escalation id="Esc_1" name="SLA" escalationCode="SLA_BREACH"/>
              <bpmn2:process id="Process_1" name="Everything" isExecutable="true">
                <bpmn2:property id="amount" name="amount"/>
                <bpmn2:dataObject id="Doc_1" name="invoice"/>
                <bpmn2:startEvent id="Start_Plain" name="Start">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:startEvent id="Start_Timer">
                  <bpmn2:timerEventDefinition><bpmn2:timeCycle>R3/PT10M</bpmn2:timeCycle></bpmn2:timerEventDefinition>
                </bpmn2:startEvent>
                <bpmn2:startEvent id="Start_Message"><bpmn2:messageEventDefinition messageRef="Msg_1"/></bpmn2:startEvent>
                <bpmn2:startEvent id="Start_Signal"><bpmn2:signalEventDefinition signalRef="Sig_1"/></bpmn2:startEvent>
                <bpmn2:startEvent id="Start_Conditional">
                  <bpmn2:conditionalEventDefinition><bpmn2:condition>${amount &gt; 10}</bpmn2:condition></bpmn2:conditionalEventDefinition>
                </bpmn2:startEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Timer">
                  <bpmn2:timerEventDefinition><bpmn2:timeDuration>PT5M</bpmn2:timeDuration></bpmn2:timerEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Message"><bpmn2:messageEventDefinition messageRef="Msg_1"/></bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Signal"><bpmn2:signalEventDefinition signalRef="Sig_1"/></bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Conditional">
                  <bpmn2:conditionalEventDefinition><bpmn2:condition>${amount &gt; 1}</bpmn2:condition></bpmn2:conditionalEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateCatchEvent id="Catch_Link"><bpmn2:linkEventDefinition name="ToEnd"/></bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Link"><bpmn2:linkEventDefinition name="ToEnd"/></bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Signal"><bpmn2:signalEventDefinition signalRef="Sig_1"/></bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Message"><bpmn2:messageEventDefinition messageRef="Msg_1"/></bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Escalation"><bpmn2:escalationEventDefinition escalationRef="Esc_1"/></bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateThrowEvent id="Throw_Plain"/>
                <bpmn2:endEvent id="End_Terminate"><bpmn2:terminateEventDefinition/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Error"><bpmn2:errorEventDefinition errorRef="Err_1"/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Message"><bpmn2:messageEventDefinition messageRef="Msg_1"/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Signal"><bpmn2:signalEventDefinition signalRef="Sig_1"/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Escalation"><bpmn2:escalationEventDefinition escalationRef="Esc_1"/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Cancel"><bpmn2:cancelEventDefinition/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Compensate"><bpmn2:compensateEventDefinition/></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Plain"/>
                <bpmn2:exclusiveGateway id="Gw_Excl" default="Flow_D"/>
                <bpmn2:inclusiveGateway id="Gw_Incl"/>
                <bpmn2:parallelGateway id="Gw_Par"/>
                <bpmn2:eventBasedGateway id="Gw_Event" eventGatewayType="Exclusive"/>
                <bpmn2:complexGateway id="Gw_Complex">
                  <bpmn2:activationCondition>${approvals &gt;= 2}</bpmn2:activationCondition>
                </bpmn2:complexGateway>
                <bpmn2:serviceTask id="Svc_Blank" name="Blank service"/>
                <bpmn2:serviceTask id="Svc_Class" name="Class" activiti:class="com.example.Delegate" flowable:class="com.example.Delegate"/>
                <bpmn2:serviceTask id="Svc_Delegate" name="Delegate" activiti:delegateExpression="${reserveStock}" flowable:delegateExpression="${reserveStock}"/>
                <bpmn2:serviceTask id="Svc_Expression" name="Expression" activiti:expression="${orders.approve(execution)}" flowable:expression="${orders.approve(execution)}" activiti:resultVariableName="approval" flowable:resultVariableName="approval"/>
                <bpmn2:serviceTask id="Svc_Mail" name="Mail" activiti:type="mail" flowable:type="mail"/>
                <bpmn2:serviceTask id="Svc_Shell" name="Shell" activiti:type="shell" flowable:type="shell"/>
                <bpmn2:serviceTask id="Svc_Http" name="HTTP" flowable:type="http"/>
                <bpmn2:scriptTask id="Script_1" name="Script" scriptFormat="groovy" activiti:resultVariable="scriptResult" flowable:resultVariable="scriptResult">
                  <bpmn2:script>println 'hello'</bpmn2:script>
                </bpmn2:scriptTask>
                <bpmn2:sendTask id="Send_1" name="Send" messageRef="Msg_1"/>
                <bpmn2:receiveTask id="Receive_1" name="Receive" messageRef="Msg_1"/>
                <bpmn2:userTask id="User_1" name="Review" activiti:assignee="${initiator}" flowable:assignee="${initiator}">
                  <bpmn2:extensionElements>
                    <activiti:formProperty id="approved" name="Approved?" type="boolean" required="true"/>
                    <flowable:formProperty id="approved" name="Approved?" type="boolean" required="true"/>
                    <activiti:taskListener event="create" class="com.example.Listener"/>
                    <flowable:taskListener event="create" class="com.example.Listener"/>
                  </bpmn2:extensionElements>
                </bpmn2:userTask>
                <bpmn2:manualTask id="Manual_1" name="Manual"/>
                <bpmn2:businessRuleTask id="Rule_1" name="Rules"/>
                <bpmn2:callActivity id="Call_1" name="Call" calledElement="Process_Sub" activiti:inheritVariables="true" flowable:calledElementType="key"/>
                <bpmn2:task id="Task_Plain" name="Plain"/>
                <bpmn2:subProcess id="Sub_1" name="Sub">
                  <bpmn2:startEvent id="Start_Sub"/>
                  <bpmn2:endEvent id="End_Sub"/>
                </bpmn2:subProcess>
                <bpmn2:subProcess id="Sub_Event" name="Event sub-process" triggeredByEvent="true">
                  <bpmn2:startEvent id="Start_EventSub"><bpmn2:errorEventDefinition/></bpmn2:startEvent>
                  <bpmn2:endEvent id="End_EventSub"/>
                </bpmn2:subProcess>
                <bpmn2:userTask id="User_Multi" name="Multi">
                  <bpmn2:multiInstanceLoopCharacteristics isSequential="true" activiti:collection="${items}" activiti:elementVariable="item" flowable:collection="${items}" flowable:elementVariable="item">
                    <bpmn2:loopCardinality>3</bpmn2:loopCardinality>
                    <bpmn2:inputDataItem id="In_1" name="items"/>
                    <bpmn2:completionCondition>${approved == true}</bpmn2:completionCondition>
                  </bpmn2:multiInstanceLoopCharacteristics>
                </bpmn2:userTask>
                <bpmn2:task id="Task_Std" name="Standard loop">
                  <bpmn2:standardLoopCharacteristics testBefore="true" loopMaximum="3">
                    <bpmn2:loopCondition>${counter &lt; 3}</bpmn2:loopCondition>
                  </bpmn2:standardLoopCharacteristics>
                </bpmn2:task>
                <bpmn2:boundaryEvent id="Bound_Timer" attachedToRef="User_1" cancelActivity="false">
                  <bpmn2:timerEventDefinition><bpmn2:timeDuration>PT1H</bpmn2:timeDuration></bpmn2:timerEventDefinition>
                </bpmn2:boundaryEvent>
                <bpmn2:boundaryEvent id="Bound_Error" attachedToRef="Svc_Blank">
                  <bpmn2:errorEventDefinition flowable:errorVariableName="caught"/>
                </bpmn2:boundaryEvent>
                <bpmn2:boundaryEvent id="Bound_Message" attachedToRef="Call_1"><bpmn2:messageEventDefinition messageRef="Msg_1"/></bpmn2:boundaryEvent>
                <bpmn2:boundaryEvent id="Bound_Signal" attachedToRef="Call_1"><bpmn2:signalEventDefinition signalRef="Sig_1"/></bpmn2:boundaryEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_Plain" targetRef="User_1">
                  <bpmn2:conditionExpression language="JUEL">${amount &gt; 10}</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_D" sourceRef="Gw_Excl" targetRef="End_Plain"/>
                <bpmn2:sequenceFlow id="Flow_Yes" name="Yes" sourceRef="Gw_Excl" targetRef="Task_Plain">
                  <bpmn2:conditionExpression>${approved}</bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    /** Every element of the fixture that has property sections, plus the definitions and the process. */
    static final List<String> ELEMENT_IDS = List.of("Definitions_1", "Process_1", "Start_Plain", "Start_Timer",
            "Start_Message", "Start_Signal", "Start_Conditional", "Catch_Timer", "Catch_Message", "Catch_Signal",
            "Catch_Conditional", "Catch_Link", "Throw_Link", "Throw_Signal", "Throw_Message", "Throw_Escalation",
            "Throw_Plain", "End_Terminate", "End_Error", "End_Message", "End_Signal", "End_Escalation", "End_Cancel",
            "End_Compensate", "End_Plain", "Gw_Excl", "Gw_Incl", "Gw_Par", "Gw_Event", "Gw_Complex", "Svc_Blank",
            "Svc_Class", "Svc_Delegate", "Svc_Expression", "Svc_Mail", "Svc_Shell", "Svc_Http", "Script_1", "Send_1",
            "Receive_1", "User_1", "Manual_1", "Rule_1", "Call_1", "Task_Plain", "Sub_1", "Sub_Event",
            "Start_EventSub", "User_Multi", "Task_Std", "Bound_Timer", "Bound_Error", "Bound_Message", "Bound_Signal",
            "Flow_1", "Flow_D", "Flow_Yes", "Msg_1", "Sig_1", "Err_1", "Esc_1");

    @Test
    void everyFieldOfEveryRuntimeHasHelp() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (ITargetRuntime runtime : RuntimeRegistry.getInstance().getAllRuntimes()) {
            for (String id : ELEMENT_IDS) {
                String where = runtime.getId() + " / " + id;
                List<PropertySection> sections = new ArrayList<>(
                        BpmnPropertySections.forElement(doc, id, runtime.getConditionLanguages()));
                sections.addAll(runtime.getPropertySections(doc, id));
                for (PropertySection section : sections) {
                    for (PropertyField field : section.fields()) {
                        checked += checkField(where + " / " + section.title(), field, problems);
                    }
                }
                String localName = doc.findElementById(id) == null ? "" : doc.findElementById(id).getLocalName();
                for (PropertyDescriptor pd : runtime.getPropertyDescriptors(localName)) {
                    if (pd.appliesTo(localName)) {
                        checked++;
                        checkText(where + " / descriptor " + pd.id(), pd.description(), pd.fieldType()
                                == PropertyDescriptor.FieldType.EXPRESSION, problems);
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), "Fields without adequate help:\n" + String.join("\n", problems));
        assertTrue(checked > 150, "The fixture should exercise many fields, checked " + checked);
    }

    /** Checks one field and its columns. Returns how many help texts were checked. */
    private static int checkField(String where, PropertyField field, List<String> problems) {
        if (field instanceof PropertyField.ActionField) {
            return 0;
        }
        if (field instanceof TextField text) {
            checkText(where + " / " + field.label(), field.tooltip(), text.hints().expression(), problems);
            return 1;
        }
        if (field instanceof TableField table) {
            int n = 1;
            checkText(where + " / " + field.label(), field.tooltip(), false, problems);
            for (Column column : table.columns()) {
                n += checkColumn(where + " / " + field.label(), column, problems);
            }
            if (table.nested() != null) {
                for (Column column : table.nested().columns()) {
                    n += checkColumn(where + " / " + table.nested().label(), column, problems);
                }
            }
            return n;
        }
        checkText(where + " / " + field.label(), field.tooltip(), false, problems);
        return 1;
    }

    private static int checkColumn(String where, Column column, List<String> problems) {
        checkText(where + " / column " + column.key(), column.tooltip(),
                column.kind() == PropertyField.ColumnKind.EXPRESSION, problems);
        return 1;
    }

    private static void checkText(String where, String help, boolean expression, List<String> problems) {
        if (help == null || help.isBlank()) {
            problems.add(where + ": help text is blank");
            return;
        }
        if (help.length() < MIN_HELP) {
            problems.add(where + ": help text is too short (" + help.length() + " characters): " + help);
        }
        if (expression && !help.contains(EXAMPLE)) {
            problems.add(where + ": expression help has no \"" + EXAMPLE + "\": " + help);
        }
    }
}
