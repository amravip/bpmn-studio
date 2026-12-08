package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.ProcessCatalog;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.ActionField;
import com.bpmnstudio.core.properties.PropertyField.BooleanField;
import com.bpmnstudio.core.properties.PropertyField.ChoiceField;
import com.bpmnstudio.core.properties.PropertyField.ReferenceField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Verifies the engine-neutral property model (roadmap item 1, step A): every edit goes through
 * {@link CommandStack}, the result validates against the OMG BPMN XSD, undo restores the exact prior XML,
 * redo reproduces the post-edit XML, and unrelated comments, CDATA and vendor extensions survive.
 */
public class PropertyEditingTest {

    private static final String COMMENT = "<!-- keep this comment -->";
    private static final String CDATA = "<![CDATA[approved == true]]>";
    private static final String VENDOR = "<vnd:marker>keep-me</vnd:marker>";

    private static final String XSI_DECL = " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"";

    private static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                               xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                               xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:vnd="urn:example:vendor"
                               id="Definitions_1" targetNamespace="http://example.org/bpmn">
              <bpmn2:message id="Message_Existing" name="Existing message"/>
              <bpmn2:signal id="Signal_1" name="Go"/>
              <bpmn2:process id="Process_1" name="Main" isExecutable="true">
                <bpmn2:startEvent id="Start_1" name="Start">
                  <!-- keep this comment -->
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:task id="Task_1" name="Review">
                  <bpmn2:extensionElements>
                    <vnd:marker>keep-me</vnd:marker>
                  </bpmn2:extensionElements>
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_2</bpmn2:outgoing>
                  <bpmn2:ioSpecification>
                    <bpmn2:inputSet/>
                    <bpmn2:outputSet/>
                  </bpmn2:ioSpecification>
                </bpmn2:task>
                <bpmn2:exclusiveGateway id="Gateway_1" name="Decide">
                  <bpmn2:incoming>Flow_2</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_3</bpmn2:outgoing>
                  <bpmn2:outgoing>Flow_5</bpmn2:outgoing>
                </bpmn2:exclusiveGateway>
                <bpmn2:intermediateCatchEvent id="Timer_1" name="Wait">
                  <bpmn2:incoming>Flow_3</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_4</bpmn2:outgoing>
                  <bpmn2:timerEventDefinition id="TimerDef_1">
                    <bpmn2:timeDate xsi:type="bpmn2:tFormalExpression">2030-01-01T00:00:00Z</bpmn2:timeDate>
                  </bpmn2:timerEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:boundaryEvent id="Boundary_1" name="Cancel" attachedToRef="Task_1">
                  <bpmn2:outgoing>Flow_6</bpmn2:outgoing>
                  <bpmn2:messageEventDefinition id="MsgDef_1" messageRef="Message_Existing"/>
                </bpmn2:boundaryEvent>
                <bpmn2:scriptTask id="Script_1" name="Compute">
                  <bpmn2:incoming>Flow_4</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_7</bpmn2:outgoing>
                  <bpmn2:script>result = 1</bpmn2:script>
                </bpmn2:scriptTask>
                <bpmn2:sendTask id="Send_1" name="Notify">
                  <bpmn2:incoming>Flow_5</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_8</bpmn2:outgoing>
                </bpmn2:sendTask>
                <bpmn2:callActivity id="Call_1" name="Sub">
                  <bpmn2:incoming>Flow_8</bpmn2:incoming>
                  <bpmn2:outgoing>Flow_9</bpmn2:outgoing>
                </bpmn2:callActivity>
                <bpmn2:endEvent id="End_1" name="End">
                  <bpmn2:incoming>Flow_6</bpmn2:incoming>
                  <bpmn2:incoming>Flow_7</bpmn2:incoming>
                  <bpmn2:incoming>Flow_9</bpmn2:incoming>
                </bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Task_1"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="Gateway_1">
                  <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression"><![CDATA[approved == true]]></bpmn2:conditionExpression>
                </bpmn2:sequenceFlow>
                <bpmn2:sequenceFlow id="Flow_3" sourceRef="Gateway_1" targetRef="Timer_1"/>
                <bpmn2:sequenceFlow id="Flow_4" sourceRef="Timer_1" targetRef="Script_1"/>
                <bpmn2:sequenceFlow id="Flow_5" sourceRef="Gateway_1" targetRef="Send_1"/>
                <bpmn2:sequenceFlow id="Flow_6" sourceRef="Boundary_1" targetRef="End_1"/>
                <bpmn2:sequenceFlow id="Flow_7" sourceRef="Script_1" targetRef="End_1"/>
                <bpmn2:sequenceFlow id="Flow_8" sourceRef="Send_1" targetRef="Call_1"/>
                <bpmn2:sequenceFlow id="Flow_9" sourceRef="Call_1" targetRef="End_1"/>
              </bpmn2:process>
              <bpmndi:BPMNDiagram id="Diagram_1">
                <bpmndi:BPMNPlane id="Plane_1" bpmnElement="Process_1"/>
              </bpmndi:BPMNDiagram>
            </bpmn2:definitions>
            """;

    private static final String EVENTS_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:vnd="urn:example:vendor"
                               id="Definitions_2" targetNamespace="http://example.org/bpmn">
              <bpmn2:message id="Message_Existing" name="Existing message"/>
              <bpmn2:error id="Error_1" name="Payment failed" errorCode="PAY_FAILED"/>
              <bpmn2:escalation id="Escalation_1" name="Warn" escalationCode="WARN"/>
              <bpmn2:escalation id="Escalation_2" name="Alarm" escalationCode="ALARM"/>
              <bpmn2:process id="Process_2" name="Events" isExecutable="true">
                <bpmn2:startEvent id="Start_2" name="Start">
                  <!-- keep this comment -->
                  <bpmn2:documentation><![CDATA[approved == true]]></bpmn2:documentation>
                  <bpmn2:outgoing>Flow_10</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:intermediateCatchEvent id="Cond_1" name="When approved">
                  <bpmn2:incoming>Flow_10</bpmn2:incoming>
                  <bpmn2:conditionalEventDefinition id="CondDef_1">
                    <bpmn2:condition xsi:type="bpmn2:tFormalExpression">approved == false</bpmn2:condition>
                  </bpmn2:conditionalEventDefinition>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateThrowEvent id="LinkThrow_1" name="Jump">
                  <bpmn2:extensionElements>
                    <vnd:marker>keep-me</vnd:marker>
                  </bpmn2:extensionElements>
                  <bpmn2:linkEventDefinition id="LinkDef_1" name="Jump"/>
                </bpmn2:intermediateThrowEvent>
                <bpmn2:intermediateCatchEvent id="LinkCatch_1" name="Arrive">
                  <bpmn2:linkEventDefinition id="LinkDef_2" name="Jump"/>
                </bpmn2:intermediateCatchEvent>
                <bpmn2:intermediateThrowEvent id="Esc_1" name="Warn ops">
                  <bpmn2:escalationEventDefinition id="EscDef_1" escalationRef="Escalation_1"/>
                </bpmn2:intermediateThrowEvent>
                <bpmn2:endEvent id="Fail_2" name="Failed">
                  <bpmn2:errorEventDefinition id="ErrDef_2"/>
                </bpmn2:endEvent>
                <bpmn2:subProcess id="Sub_2" name="Handle escalation" triggeredByEvent="true">
                  <bpmn2:startEvent id="SubStart_2" name="Escalated">
                    <bpmn2:outgoing>Flow_13</bpmn2:outgoing>
                    <bpmn2:escalationEventDefinition id="SubStartDef_2" escalationRef="Escalation_2"/>
                  </bpmn2:startEvent>
                  <bpmn2:endEvent id="SubEnd_2" name="Handled">
                    <bpmn2:incoming>Flow_13</bpmn2:incoming>
                  </bpmn2:endEvent>
                  <bpmn2:sequenceFlow id="Flow_13" sourceRef="SubStart_2" targetRef="SubEnd_2"/>
                </bpmn2:subProcess>
                <bpmn2:sequenceFlow id="Flow_10" sourceRef="Start_2" targetRef="Cond_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    // ---------------------------------------------------------------- tests

    @Test
    void baselineFixtureIsSchemaValid() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        assertNoSchemaErrors(doc);
    }

    @Test
    void timerTypeSwitchDateToCycleReplacesChildAndRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        ChoiceField type = (ChoiceField) field(sections(doc, "Timer_1"), "timer", "Type");
        assertEquals("timeDate", type.value().get());

        String after = roundTrip(doc, stack, type.setter().apply("timeCycle"));

        assertTrue(after.contains("<bpmn2:timeCycle"), after);
        assertFalse(after.contains("<bpmn2:timeDate"), after);
        assertTrue(after.contains(">2030-01-01T00:00:00Z</bpmn2:timeCycle>"), "expression text is kept");
        assertEquals("timeCycle", ((ChoiceField) field(sections(doc, "Timer_1"), "timer", "Type")).value().get());
    }

    @Test
    void messageReferenceCreateNewAddsMessageAndReferenceInOneUndoStep() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        ReferenceField ref = (ReferenceField) field(sections(doc, "Send_1"), "task", "Message");
        assertNotNull(ref.createNewNamed(), "send task message reference can create a message");

        String after = roundTrip(doc, stack, ref.createNewNamed().apply("Order received"));

        assertTrue(after.contains("id=\"Message_1\""), after);
        assertTrue(after.contains("name=\"Order received\""), after);
        assertTrue(after.contains("messageRef=\"Message_1\""), after);
    }

    @Test
    void loopCycleNoneParallelSequentialStandardNoneRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        String start = snapshot(doc);

        setLoop(doc, stack, "parallel");
        String parallel = doc.toXmlString();
        assertTrue(parallel.contains("<bpmn2:multiInstanceLoopCharacteristics"), parallel);
        assertFalse(parallel.contains("isSequential"), "parallel omits the default isSequential=false");
        assertNoSchemaErrors(doc);

        setLoop(doc, stack, "sequential");
        String sequential = doc.toXmlString();
        assertTrue(sequential.contains("isSequential=\"true\""), sequential);
        assertNoSchemaErrors(doc);

        setLoop(doc, stack, "standard");
        String standard = doc.toXmlString();
        assertTrue(standard.contains("<bpmn2:standardLoopCharacteristics"), standard);
        assertFalse(standard.contains("multiInstanceLoopCharacteristics"), standard);
        assertNoSchemaErrors(doc);

        setLoop(doc, stack, "none");
        assertFalse(doc.toXmlString().contains("LoopCharacteristics"));
        assertNoSchemaErrors(doc);

        // Setting the current value again is a no-op for the UI.
        ChoiceField loop = (ChoiceField) field(sections(doc, "Task_1"), "loop", "Loop type");
        assertNull(loop.setter().apply("none"));

        for (int i = 0; i < 4; i++) {
            stack.undo();
        }
        assertEquals(start, doc.toXmlString(), "undoing the whole cycle restores the original XML");
        assertPreserved(start);
    }

    @Test
    void scriptWithLessThanIsStoredInCdata() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        TextField script = (TextField) field(sections(doc, "Script_1"), "script", "Script");

        String after = roundTrip(doc, stack, script.setter().apply("if (x < 3 && y > 1) return;"));

        assertTrue(after.contains("<![CDATA[if (x < 3 && y > 1) return;]]>"), after);
    }

    @Test
    void callActivityCalledElementOffersDocumentProcesses() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        ReferenceField called = (ReferenceField) field(sections(doc, "Call_1"), "callActivity", "Called element");
        assertTrue(called.options().get().stream().anyMatch(c -> c.value().equals("Process_1")));
        assertNull(called.createNewNamed(), "processes are not created from this field");

        String after = roundTrip(doc, stack, called.setter().apply("Process_1"));

        assertTrue(after.contains("calledElement=\"Process_1\""), after);
    }

    @Test
    void gatewayDefaultSetViaSequenceFlowIsDefaultFlow() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        BooleanField isDefault = (BooleanField) field(sections(doc, "Flow_3"), "sequenceFlow", "Is default flow");
        assertFalse(isDefault.value().get());

        String after = roundTrip(doc, stack, isDefault.setter().apply(true));

        assertTrue(after.contains("default=\"Flow_3\""), after);
        ChoiceField gatewayDefault = (ChoiceField) field(sections(doc, "Gateway_1"), "gateway", "Default flow");
        assertEquals("Flow_3", gatewayDefault.value().get());
    }

    @Test
    void boundaryCancelActivityFalseWritesAttributeAndTrueRemovesIt() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        BooleanField cancel = (BooleanField) field(sections(doc, "Boundary_1"), "boundary", "Cancel activity");
        assertTrue(cancel.value().get(), "absent cancelActivity reads as true");

        String after = roundTrip(doc, stack, cancel.setter().apply(false));
        assertTrue(after.contains("cancelActivity=\"false\""), after);

        BooleanField cancelAgain = (BooleanField) field(sections(doc, "Boundary_1"), "boundary", "Cancel activity");
        stack.execute(cancelAgain.setter().apply(true));
        assertFalse(doc.toXmlString().contains("cancelActivity"), "true is the default and is not written");
        assertNoSchemaErrors(doc);
    }

    @Test
    void removeIsDisabledForReferencedMessageAndEnabledForUnreferencedSignal() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<PropertySection> global = BpmnPropertySections.forElement(doc, null);
        ActionField messageRemove = (ActionField) field(global, "messages", "Remove");
        assertFalse(messageRemove.enabled());
        assertTrue(messageRemove.tooltip().startsWith("Referenced by"), messageRemove.tooltip());
        assertTrue(messageRemove.tooltip().contains("Boundary_1") || messageRemove.tooltip().contains("messageEventDefinition"),
                messageRemove.tooltip());

        ActionField signalRemove = (ActionField) field(global, "signals", "Remove");
        assertTrue(signalRemove.enabled());
    }

    @Test
    void addAndRemoveSignalUndoRestoresExactPosition() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        String start = snapshot(doc);

        ActionField remove = (ActionField) field(sections(doc, null), "signals", "Remove");
        stack.execute(remove.action().get());
        assertFalse(doc.toXmlString().contains("Signal_1"));
        stack.undo();
        assertEquals(start, doc.toXmlString(), "undo re-inserts the signal at the same position");

        ActionField add = (ActionField) field(sections(doc, null), "signals", "Add signal");
        stack.execute(add.action().get());
        String added = doc.toXmlString();
        assertTrue(added.contains("id=\"Signal_2\""), added);
        assertTrue(added.indexOf("id=\"Signal_2\"") < added.indexOf("<bpmn2:process"),
                "new signal is placed before the first process");
        assertNoSchemaErrors(doc);
        stack.undo();
        assertEquals(start, doc.toXmlString(), "undo removes the added signal and its whitespace");
        stack.redo();
        assertEquals(added, doc.toXmlString());
    }

    @Test
    void loopCharacteristicsIsInsertedAfterIncomingOutgoingAndIoSpecification() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        setLoop(doc, stack, "parallel");

        Element task = doc.findElementById("Task_1");
        List<String> names = BpmnXml.bpmnChildren(task).stream().map(Element::getLocalName).toList();
        assertEquals(List.of("extensionElements", "incoming", "outgoing", "ioSpecification",
                "multiInstanceLoopCharacteristics"), names);
        assertNoSchemaErrors(doc);
    }

    @Test
    void flowConditionIsCdataAndBlankRemovesIt() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        TextField condition = (TextField) field(sections(doc, "Flow_3"), "sequenceFlow", "Condition");

        String after = roundTrip(doc, stack, condition.setter().apply("amount > 100"));
        assertTrue(after.contains("<![CDATA[amount > 100]]>"), after);
        assertTrue(after.contains("xsi:type=\"bpmn2:tFormalExpression\""), after);

        stack.execute(((TextField) field(sections(doc, "Flow_3"), "sequenceFlow", "Condition"))
                .setter().apply(""));
        assertNull(BpmnXml.findChild(doc.findElementById("Flow_3"), "conditionExpression"),
                "blank removes the expression on Flow_3");
        assertNotNull(BpmnXml.findChild(doc.findElementById("Flow_2"), "conditionExpression"),
                "Flow_2 keeps its own condition");
        assertNoSchemaErrors(doc);
    }

    @Test
    void processExecutableIsWrittenExplicitlyAndProcessTypeRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        BooleanField executable = (BooleanField) field(sections(doc, null), "process", "Executable");
        assertTrue(executable.value().get());

        String after = roundTrip(doc, stack, executable.setter().apply(false));
        assertTrue(after.contains("isExecutable=\"false\""), after);

        ChoiceField type = (ChoiceField) field(sections(doc, null), "process", "Process type");
        String typed = roundTrip(doc, stack, type.setter().apply("Public"));
        assertTrue(typed.contains("processType=\"Public\""), typed);
    }

    @Test
    void editedAttributesListsCoreAttributesPerElementTypeSoRuntimeDuplicatesCanBeHidden() {
        assertTrue(BpmnPropertySections.editedAttributes("process").contains("isExecutable"));
        assertTrue(BpmnPropertySections.editedAttributes("process").contains("processType"));
        assertFalse(BpmnPropertySections.editedAttributes("userTask").contains("isExecutable"));
        assertTrue(BpmnPropertySections.editedAttributes("receiveTask").contains("instantiate"));
        assertTrue(BpmnPropertySections.editedAttributes("exclusiveGateway").contains("gatewayDirection"));
        assertTrue(BpmnPropertySections.editedAttributes("sequenceFlow").isEmpty());
        assertThrows(NullPointerException.class, () -> BpmnPropertySections.editedAttributes(null));
    }

    @Test
    void undoRemovesXsiDeclarationThatTheEditAdded() throws IOException {
        String noXsi = FIXTURE.replace(XSI_DECL, "").replace(" xsi:type=\"bpmn2:tFormalExpression\"", "");
        BpmnDocument doc = BpmnDocument.fromString(noXsi);
        CommandStack stack = new CommandStack();
        assertFalse(doc.toXmlString().contains("xmlns:xsi"));

        ChoiceField type = (ChoiceField) field(sections(doc, "Timer_1"), "timer", "Type");
        String after = roundTrip(doc, stack, type.setter().apply("timeDuration"));

        assertTrue(after.contains("xmlns:xsi="), "the switch declares xsi for xsi:type");
        assertTrue(after.contains("<bpmn2:timeDuration"), after);
    }

    @Test
    void processCatalogReadsValidInputAndNeverThrows() {
        assertEquals(List.of(new Choice("Process_1", "Main")),
                ProcessCatalog.readProcesses(FIXTURE.getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of(), ProcessCatalog.readProcesses("<bpmn2:definitions><unclosed".getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of(), ProcessCatalog.readProcesses(new byte[0]));
        assertEquals(List.of(), ProcessCatalog.readProcesses(null));
        assertEquals(List.of(), ProcessCatalog.readProcesses("<x/>".getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of(), ProcessCatalog.readProcesses(
                "<!DOCTYPE d [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><d>&e;</d>".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void conditionalEventDefinitionExpressionRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        assertNoSchemaErrors(doc);
        CommandStack stack = new CommandStack();
        TextField condition = (TextField) field(sections(doc, "Cond_1"), "conditional", "Condition");
        assertEquals("approved == false", condition.value().get());

        String after = roundTrip(doc, stack, condition.setter().apply("amount >= 500"));

        assertTrue(after.contains("<![CDATA[amount >= 500]]>"), after);
        assertTrue(after.contains("conditionalEventDefinition"), after);
        assertEquals("amount >= 500", ((TextField) field(sections(doc, "Cond_1"), "conditional", "Condition"))
                .value().get());
    }

    @Test
    void linkEventNameRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        CommandStack stack = new CommandStack();
        TextField linkName = (TextField) field(sections(doc, "LinkThrow_1"), "link", "Link name");
        assertEquals("Jump", linkName.value().get());

        String after = roundTrip(doc, stack, linkName.setter().apply("Jump to end"));

        assertTrue(after.contains("linkEventDefinition id=\"LinkDef_1\""), after);
        assertTrue(after.contains("name=\"Jump to end\""), after);
        assertTrue(after.contains("<vnd:marker>keep-me</vnd:marker>"), after);
    }

    @Test
    void errorReferenceCreateNewAddsErrorAndReferenceInOneUndoStep() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        CommandStack stack = new CommandStack();
        ReferenceField ref = (ReferenceField) field(sections(doc, "Fail_2"), "error", "Error");
        assertNotNull(ref.createNewNamed(), "error reference can create an error");
        assertEquals("", ref.currentId().get(), "end event starts without an error reference");

        String after = roundTrip(doc, stack, ref.createNewNamed().apply("Card declined"));

        assertTrue(after.contains("<bpmn2:error id=\"Error_2\" name=\"Card declined\"/>"), after);
        assertTrue(after.contains("errorRef=\"Error_2\""), after);
    }

    @Test
    void escalationReferenceRoundTripsAndUnchangedValueIsNoOp() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        CommandStack stack = new CommandStack();
        ReferenceField esc = (ReferenceField) field(sections(doc, "Esc_1"), "escalation", "Escalation");
        assertEquals("Escalation_1", esc.currentId().get());
        List<String> ids = esc.options().get().stream().map(Choice::value).toList();
        assertTrue(ids.containsAll(List.of("Escalation_1", "Escalation_2")), ids.toString());
        assertNull(esc.setter().apply("Escalation_1"), "same escalation is a no-op");

        String after = roundTrip(doc, stack, esc.setter().apply("Escalation_2"));

        assertTrue(after.contains("escalationRef=\"Escalation_2\""), after);
        assertFalse(after.contains("escalationRef=\"Escalation_1\""), after);
    }

    @Test
    void startEventIsInterruptingFalseInsideEventSubprocessRoundTrips() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        CommandStack stack = new CommandStack();
        BooleanField interrupting = (BooleanField) field(sections(doc, "SubStart_2"), "start", "Is interrupting");
        assertTrue(interrupting.value().get(), "absent isInterrupting reads as true");

        String after = roundTrip(doc, stack, interrupting.setter().apply(false));

        assertTrue(after.contains("isInterrupting=\"false\""), after);
    }

    @Test
    void globalMessageNameAndErrorCodeAreEditableFromGlobalSections() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(EVENTS_FIXTURE);
        CommandStack stack = new CommandStack();
        TextField messageName = (TextField) field(sections(doc, null), "messages", "Name (Message_Existing)");

        String renamed = roundTrip(doc, stack, messageName.setter().apply("Renamed message"));

        assertTrue(renamed.contains("<bpmn2:message id=\"Message_Existing\" name=\"Renamed message\"/>"), renamed);
        assertFalse(renamed.contains("Existing message"), renamed);

        TextField errorCode = (TextField) field(sections(doc, null), "errors", "Error code (Error_1)");
        assertEquals("PAY_FAILED", errorCode.value().get());
        String recoded = roundTrip(doc, stack, errorCode.setter().apply("PAY_DECLINED"));

        assertTrue(recoded.contains("errorCode=\"PAY_DECLINED\""), recoded);
        assertFalse(recoded.contains("PAY_FAILED"), recoded);
    }

    // ---------------------------------------------------------------- helpers

    private static List<PropertySection> sections(BpmnDocument doc, String id) {
        return BpmnPropertySections.forElement(doc, id);
    }

    private static PropertyField field(List<PropertySection> sections, String sectionId, String label) {
        Optional<PropertyField> found = sections.stream()
                .filter(s -> s.id().equals(sectionId))
                .flatMap(s -> s.fields().stream())
                .filter(f -> f.label().equals(label))
                .findFirst();
        return found.orElseThrow(() -> new AssertionError("No field '" + label + "' in section " + sectionId));
    }

    private static void setLoop(BpmnDocument doc, CommandStack stack, String value) {
        ChoiceField loop = (ChoiceField) field(sections(doc, "Task_1"), "loop", "Loop type");
        ICommand cmd = loop.setter().apply(value);
        assertNotNull(cmd, "loop type " + value + " should change the task");
        stack.execute(cmd);
    }

    /** Captures the serialized XML with the dirty flag forced on, so before/after strings are comparable. */
    private static String snapshot(BpmnDocument doc) throws IOException {
        doc.markDirty();
        return doc.toXmlString();
    }

    /**
     * Executes the command, checks validity and preservation, then undoes and redoes it, comparing the
     * XML at each step. Returns the post-edit XML.
     */
    private static String roundTrip(BpmnDocument doc, CommandStack stack, ICommand cmd) throws IOException {
        assertNotNull(cmd, "setter should return a command for a changed value");
        String before = snapshot(doc);
        stack.execute(cmd);
        String after = doc.toXmlString();
        assertNoSchemaErrors(doc);
        assertPreserved(after);
        stack.undo();
        assertEquals(before, doc.toXmlString(), "undo must restore the exact prior XML");
        stack.redo();
        assertEquals(after, doc.toXmlString(), "redo must reproduce the post-edit XML");
        return after;
    }

    private static void assertNoSchemaErrors(BpmnDocument doc) throws IOException {
        List<ValidationIssue> errors = new BpmnSchemaValidator().validate(doc).stream()
                .filter(i -> i.severity() == ValidationSeverity.ERROR)
                .toList();
        assertTrue(errors.isEmpty(), "Schema errors: " + errors);
    }

    private static void assertPreserved(String xml) {
        assertTrue(xml.contains(COMMENT), "comment preserved");
        assertTrue(xml.contains(CDATA), "CDATA preserved");
        assertTrue(xml.contains(VENDOR), "vendor extension preserved");
    }
}
