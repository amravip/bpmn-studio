package com.bpmnstudio.engine.compat;

import static com.bpmnstudio.engine.compat.Versions.at;
import static com.bpmnstudio.engine.compat.Versions.assumeAtLeast;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.activiti.bpmn.converter.BpmnXMLConverter;
import org.activiti.bpmn.model.ActivitiListener;
import org.activiti.bpmn.model.BoundaryEvent;
import org.activiti.bpmn.model.BpmnModel;
import org.activiti.bpmn.model.CallActivity;
import org.activiti.bpmn.model.EndEvent;
import org.activiti.bpmn.model.ErrorEventDefinition;
import org.activiti.bpmn.model.EventListener;
import org.activiti.bpmn.model.FieldExtension;
import org.activiti.bpmn.model.FlowElement;
import org.activiti.bpmn.model.FormProperty;
import org.activiti.bpmn.model.IOParameter;
import org.activiti.bpmn.model.MapExceptionEntry;
import org.activiti.bpmn.model.MultiInstanceLoopCharacteristics;
import org.activiti.bpmn.model.Process;
import org.activiti.bpmn.model.ScriptTask;
import org.activiti.bpmn.model.SequenceFlow;
import org.activiti.bpmn.model.ServiceTask;
import org.activiti.bpmn.model.StartEvent;
import org.activiti.bpmn.model.TerminateEventDefinition;
import org.activiti.bpmn.model.TimerEventDefinition;
import org.activiti.bpmn.model.UserTask;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;

/**
 * Activiti BpmnXMLConverter (org.activiti:activiti-bpmn-converter, version from {@code -Dactiviti.version})
 * parsing the XML that BPMN Studio's Activiti editing produces. Every assertion names engine, version and element.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ActivitiConverterCompatTest {

    private static final String ENGINE = "activiti";
    private static final String V = Versions.ACTIVITI;

    private static byte[] xml;
    private static BpmnModel model;
    private static Process process;

    @BeforeAll
    static void editAndParse() throws Exception {
        xml = EditedBpmn.build(new ActivitiTargetRuntime(), false).getBytes(StandardCharsets.UTF_8);
        model = parse(xml, false);
        process = model.getMainProcess();
        assertNotNull(process, at(ENGINE, V, "process") + "no executable process parsed");
    }

    private static BpmnModel parse(byte[] bytes, boolean validateSchema) {
        return new BpmnXMLConverter().convertToBpmnModel(() -> new ByteArrayInputStream(bytes), validateSchema, false);
    }

    private static <T extends FlowElement> T el(String id, Class<T> type) {
        FlowElement e = process.getFlowElements().stream().filter(f -> id.equals(f.getId())).findFirst().orElse(null);
        assertNotNull(e, at(ENGINE, V, id) + "element missing after parse");
        assertInstanceOf(type, e, at(ENGINE, V, id) + "unexpected element type");
        return type.cast(e);
    }

    private static String msg(String id) {
        return at(ENGINE, V, id);
    }

    // ------------------------------------------------------------------ parsing

    /** Writes the saved XML under target/ so a failing engine reading can be inspected next to the report. */
    @Test
    void writesTheEditedXmlForInspection() throws Exception {
        java.nio.file.Path out = java.nio.file.Path.of("target", "engine-compat", "activiti-" + V + ".bpmn");
        java.nio.file.Files.createDirectories(out.getParent());
        java.nio.file.Files.write(out, xml);
        System.out.println("[xml] " + out.toAbsolutePath());
        System.out.println("[model] " + msg("process") + "parsed flow element ids: "
                + process.getFlowElements().stream().map(FlowElement::getId).toList());
    }

    /**
     * Informational probe for a parser truncation: the flow elements after a multi-instance user task. Prints how
     * many elements survive when the multi-instance children are removed, one at a time. Never fails.
     */
    @Test
    void multiInstanceTruncationProbe() {
        String edited = new String(xml, StandardCharsets.UTF_8);
        String mi = edited.substring(edited.indexOf("<bpmn2:multiInstanceLoopCharacteristics"),
                edited.indexOf("</bpmn2:multiInstanceLoopCharacteristics>") + "</bpmn2:multiInstanceLoopCharacteristics>".length());
        String noCompletion = mi.replaceAll("<bpmn2:completionCondition>.*</bpmn2:completionCondition>", "");
        String noCardinality = mi.replaceAll("<bpmn2:loopCardinality>.*</bpmn2:loopCardinality>", "");
        String noChildren = mi.replaceAll("<bpmn2:loopCardinality>.*</bpmn2:loopCardinality>", "")
                .replaceAll("<bpmn2:completionCondition>.*</bpmn2:completionCondition>", "");
        for (var variant : java.util.Map.of("as saved", mi, "without completionCondition", noCompletion,
                "without loopCardinality", noCardinality, "without both children", noChildren,
                "without the whole multiInstance element", "",
                "bare multiInstance element", "<bpmn2:multiInstanceLoopCharacteristics isSequential=\"false\"/>",
                "multiInstance without activiti attributes", mi.replaceAll(" activiti:[a-zA-Z]+=\"[^\"]*\"", "")).entrySet()) {
            String alt = edited.replace(mi, variant.getValue());
            Process p = parse(alt.getBytes(StandardCharsets.UTF_8), false).getMainProcess();
            System.out.println("[probe] " + msg("Multi_1") + variant.getKey() + ": " + p.getFlowElements().size()
                    + " flow elements, sequence flows " + p.getFlowElements().stream()
                    .filter(f -> f instanceof SequenceFlow).count());
        }
    }

    @Test
    void parsesWithSchemaValidationOff() {
        assertNotNull(process, msg("process") + "no process");
        assertEquals("Compat_Process", process.getId(), msg("process"));
    }

    /** The converter must return every element of the saved process, not a silent prefix of it. */
    @Test
    void parsesEveryFlowElementOfTheProcess() {
        long flows = process.getFlowElements().stream().filter(f -> f instanceof SequenceFlow).count();
        assertEquals(8, flows, msg("process") + "sequence flows parsed (Activiti 9 MultiInstanceParser consumes the task"
                + " end tag when the loop element is the last child with no whitespace after it; the editor's"
                + " multiInstance.compactEndTag quick fix must have prevented that, see ActivitiTruncationProbeTest)");
        assertNotNull(process.getFlowElements().stream().filter(f -> "End_Terminate".equals(f.getId())).findFirst()
                .orElse(null), msg("End_Terminate") + "end event after the multi-instance task was not parsed");
    }

    /**
     * Control for the truncation above: the same XML with one newline before the task end tag must parse completely
     * on every release, which shows the cause is the whitespace-free layout and not the content of the process.
     */
    @Test
    void parsesEveryFlowElementWhenTheTaskEndTagFollowsWhitespace() {
        // The editor warned about the compact layout and its quick fix put a line break before the end tag.
        assertTrue(EditedBpmn.APPLIED_FIXES.contains("activiti.multiInstance.compactEndTag@Multi_1"),
                msg("Multi_1") + "the editor did not offer the compact end tag fix: " + EditedBpmn.APPLIED_FIXES);
        String edited = new String(xml, StandardCharsets.UTF_8);
        assertTrue(java.util.regex.Pattern.compile("</bpmn2:multiInstanceLoopCharacteristics>\\s+</bpmn2:userTask>")
                .matcher(edited).find(), msg("Multi_1") + "no whitespace before the task end tag after the fix");
        Process p = parse(xml, false).getMainProcess();
        assertEquals(8, p.getFlowElements().stream().filter(f -> f instanceof SequenceFlow).count(),
                msg("process") + "sequence flows parsed with whitespace before the task end tag");
    }

    @Test
    void parsesWithSchemaValidationOn() {
        BpmnModel validated = assertDoesNotThrow(() -> parse(xml, true),
                msg("process") + "schema-validated conversion threw");
        assertNotNull(validated.getMainProcess(), msg("process") + "schema-validated conversion lost the process");
    }

    // ------------------------------------------------------------------ service tasks

    @Test
    void serviceTaskClassWithFieldInjection() {
        ServiceTask t = el("Svc_Class", ServiceTask.class);
        assertEquals("class", t.getImplementationType(), msg("Svc_Class") + "implementation type");
        assertEquals("com.acme.OrderDelegate", t.getImplementation(), msg("Svc_Class") + "class");
        List<FieldExtension> fields = t.getFieldExtensions();
        assertEquals(3, fields.size(), msg("Svc_Class") + "field count " + fields.size());
        assertEquals("a", fields.get(0).getFieldName(), msg("Svc_Class") + "field a name");
        assertEquals("one", fields.get(0).getStringValue(), msg("Svc_Class") + "string field value");
        assertEquals("b", fields.get(1).getFieldName(), msg("Svc_Class") + "field b name");
        assertEquals("${two}", fields.get(1).getExpression(), msg("Svc_Class") + "expression field value");
        assertEquals("line1\nline2", fields.get(2).getStringValue(), msg("Svc_Class") + "multi-line CDATA field");
    }

    @Test
    void serviceTaskSkipExpression() {
        assertEquals("${skipIt}", el("Svc_Class", ServiceTask.class).getSkipExpression(),
                msg("Svc_Class") + "skipExpression");
    }

    @Test
    void serviceTaskDelegateExpression() {
        ServiceTask t = el("Svc_Delegate", ServiceTask.class);
        assertEquals("delegateExpression", t.getImplementationType(), msg("Svc_Delegate") + "implementation type");
        assertEquals("${orderDelegate}", t.getImplementation(), msg("Svc_Delegate") + "delegate expression");
    }

    @Test
    void serviceTaskExpressionWithResultVariable() {
        ServiceTask t = el("Svc_Expr", ServiceTask.class);
        assertEquals("expression", t.getImplementationType(), msg("Svc_Expr") + "implementation type");
        assertEquals("${orders.approve(execution)}", t.getImplementation(), msg("Svc_Expr") + "expression");
        assertEquals("approval", t.getResultVariableName(), msg("Svc_Expr") + "resultVariableName");
    }

    @Test
    void serviceTaskAsyncNonExclusiveAndFailedJobRetry() {
        ServiceTask t = el("Svc_Class", ServiceTask.class);
        assertTrue(t.isAsynchronous(), msg("Svc_Class") + "async");
        if (Versions.atLeast(V, "6.0.0")) {
            assertFalse(Versions.flag(t, "isExclusive"), msg("Svc_Class") + "exclusive=false");
        } else {
            assertTrue(Versions.flag(t, "isNotExclusive"), msg("Svc_Class") + "exclusive=false (5.x models isNotExclusive)");
        }
        assertEquals("R5/PT7M", t.getFailedJobRetryTimeCycleValue(), msg("Svc_Class") + "failedJobRetryTimeCycle");
    }

    @Test
    void serviceTaskMapException() {
        List<MapExceptionEntry> maps = el("Svc_Class", ServiceTask.class).getMapExceptions();
        assertEquals(1, maps.size(), msg("Svc_Class") + "mapException count");
        MapExceptionEntry m = maps.get(0);
        assertEquals("E1", m.getErrorCode(), msg("Svc_Class") + "mapException errorCode");
        assertEquals("com.acme.BadInput", m.getClassName(), msg("Svc_Class") + "mapException class");
        assertTrue(m.isAndChildren(), msg("Svc_Class") + "mapException includeChildExceptions");
    }

    // ------------------------------------------------------------------ listeners

    @Test
    void executionListenersOnProcess() {
        List<ActivitiListener> ls = process.getExecutionListeners();
        assertEquals(2, ls.size(), msg("process") + "execution listener count");
        assertEquals("start", ls.get(0).getEvent(), msg("process") + "start event");
        assertEquals("com.acme.ProcessStart", ls.get(0).getImplementation(), msg("process") + "start class");
        assertEquals("fast", ls.get(0).getFieldExtensions().get(0).getStringValue(),
                msg("process") + "nested field of listener");
        assertEquals("${audit.end(execution)}", ls.get(1).getImplementation(), msg("process") + "end expression");
    }

    @Test
    void executionListenersOnServiceTaskAndSequenceFlow() {
        List<ActivitiListener> task = el("Svc_Class", ServiceTask.class).getExecutionListeners();
        assertEquals(2, task.size(), msg("Svc_Class") + "listener count");
        assertEquals("com.acme.Start", task.get(0).getImplementation(), msg("Svc_Class") + "start listener class");
        SequenceFlow flow = el("Flow_1", SequenceFlow.class);
        List<ActivitiListener> take = flow.getExecutionListeners();
        assertEquals(2, take.size(), msg("Flow_1") + "listener count");
        assertEquals("take", take.get(0).getEvent(), msg("Flow_1") + "take event");
        assertEquals("com.acme.Take", take.get(0).getImplementation(), msg("Flow_1") + "take class");
        assertEquals("fast", take.get(0).getFieldExtensions().get(0).getStringValue(), msg("Flow_1") + "nested field");
        assertEquals("${audit.log()}", take.get(1).getImplementation(), msg("Flow_1") + "take expression");
    }

    @Test
    void onTransactionIsReadOnlyFromActiviti6() {
        assumeAtLeast("activiti", V, "6.0.0", "listener onTransaction");
        ActivitiListener end = el("Svc_Class", ServiceTask.class).getExecutionListeners().get(1);
        assertEquals("committed", Versions.call(end, "getOnTransaction"), msg("Svc_Class") + "onTransaction");
        assertEquals("committed", Versions.call(process.getExecutionListeners().get(1), "getOnTransaction"),
                msg("process") + "onTransaction");
    }

    @Test
    void taskListenersOnUserTask() {
        List<ActivitiListener> ls = el("User_1", UserTask.class).getTaskListeners();
        assertEquals(3, ls.size(), msg("User_1") + "task listener count");
        assertEquals("create", ls.get(0).getEvent(), msg("User_1") + "create event");
        assertEquals("com.acme.TaskCreate", ls.get(0).getImplementation(), msg("User_1") + "create class");
        assertEquals("assignment", ls.get(1).getEvent(), msg("User_1") + "assignment event");
        assertEquals("${assigner.assign(task)}", ls.get(1).getImplementation(), msg("User_1") + "assignment expression");
        assertEquals("complete", ls.get(2).getEvent(), msg("User_1") + "complete event");
    }

    @Test
    void engineEventListenersOnProcess() {
        List<EventListener> ls = process.getEventListeners();
        assertEquals(2, ls.size(), msg("process") + "event listener count");
        assertEquals("TASK_CREATED,TASK_COMPLETED", ls.get(0).getEvents(), msg("process") + "events");
        assertEquals("task", ls.get(0).getEntityType(), msg("process") + "entityType");
        assertEquals("com.acme.TaskEvents", ls.get(0).getImplementation(), msg("process") + "class");
        // throwEvent=signal: the converter has no throwEvent getter in any Activiti release we test, so the
        // signal name is read through the implementation fields only. Reported in the matrix, not assumed.
        assertEquals("ENTITY_CREATED", ls.get(1).getEvents(), msg("process") + "second listener events");
        assertEquals("processStarted", ls.get(1).getImplementation(), msg("process") + "throwEvent signalName");
    }

    // ------------------------------------------------------------------ user task

    @Test
    void userTaskAttributes() {
        UserTask u = el("User_1", UserTask.class);
        assertEquals("${initiator}", u.getAssignee(), msg("User_1") + "assignee");
        assertEquals(List.of("kermit", "gonzo"), u.getCandidateUsers(), msg("User_1") + "candidateUsers");
        assertEquals(List.of("managers"), u.getCandidateGroups(), msg("User_1") + "candidateGroups");
        assertEquals("PT2H", u.getDueDate(), msg("User_1") + "dueDate");
        assertEquals("50", u.getPriority(), msg("User_1") + "priority");
        assertEquals("reviewForm", u.getFormKey(), msg("User_1") + "formKey");
        assertEquals("finance", u.getCategory(), msg("User_1") + "category");
        assertEquals("fozzie", u.getOwner(), msg("User_1") + "owner");
    }

    @Test
    void formPropertiesWithEnumValuesDateAndFlags() {
        List<FormProperty> props = el("User_1", UserTask.class).getFormProperties();
        assertEquals(2, props.size(), msg("User_1") + "form property count");
        FormProperty decision = props.get(0);
        assertEquals("decision", decision.getId(), msg("User_1") + "id");
        assertEquals("enum", decision.getType(), msg("User_1") + "type");
        assertTrue(decision.isRequired(), msg("User_1") + "required");
        assertTrue(decision.isReadable() && decision.isWriteable(), msg("User_1") + "readable/writable");
        assertEquals(List.of("yes", "no"), decision.getFormValues().stream().map(v -> v.getId()).toList(),
                msg("User_1") + "enum values");
        FormProperty due = props.get(1);
        assertEquals("date", due.getType(), msg("User_1") + "date type");
        assertEquals("dd-MM-yyyy", due.getDatePattern(), msg("User_1") + "datePattern");
        assertFalse(due.isWriteable(), msg("User_1") + "writable=false");
    }

    // ------------------------------------------------------------------ start event, process, script, call activity

    @Test
    void startEventInitiatorAndFormKeyAndProcessStarters() {
        StartEvent s = el("Start_1", StartEvent.class);
        assertEquals("initiator", s.getInitiator(), msg("Start_1") + "initiator");
        assertEquals("startForm", s.getFormKey(), msg("Start_1") + "formKey");
        assertEquals(List.of("kermit", "gonzo"), process.getCandidateStarterUsers(), msg("process") + "candidateStarterUsers");
        assertEquals(List.of("managers"), process.getCandidateStarterGroups(), msg("process") + "candidateStarterGroups");
    }

    @Test
    void scriptTaskResultVariableAndAutoStore() {
        ScriptTask s = el("Script_1", ScriptTask.class);
        assertEquals("scriptResult", s.getResultVariable(), msg("Script_1") + "resultVariable");
        assertTrue(s.isAutoStoreVariables(), msg("Script_1") + "autoStoreVariables");
    }

    @Test
    void callActivityMappingsAndInheritance() {
        CallActivity c = el("Call_1", CallActivity.class);
        assertEquals("SubProcess_1", c.getCalledElement(), msg("Call_1") + "calledElement");
        assertTrue(c.isInheritVariables(), msg("Call_1") + "inheritVariables");
        List<IOParameter> in = c.getInParameters();
        assertEquals(2, in.size(), msg("Call_1") + "in mapping count");
        assertEquals("orderId", in.get(0).getSource(), msg("Call_1") + "in source");
        assertEquals("id", in.get(0).getTarget(), msg("Call_1") + "in target");
        assertEquals("${order.total}", in.get(1).getSourceExpression(), msg("Call_1") + "in sourceExpression");
        assertEquals("approved", c.getOutParameters().get(0).getTarget(), msg("Call_1") + "out target");
    }

    @Test
    void callActivityBusinessKeyFromActiviti6() {
        assumeAtLeast("activiti", V, "6.0.0", "call activity businessKey");
        CallActivity c = el("Call_1", CallActivity.class);
        assertEquals("${orderId}", Versions.call(c, "getBusinessKey"), msg("Call_1") + "businessKey");
    }

    // ------------------------------------------------------------------ timers, multi-instance, errors, terminate

    @Test
    void timerBoundaryCycleBusinessCalendarAndEndDate() {
        BoundaryEvent b = el("Timer_1", BoundaryEvent.class);
        TimerEventDefinition t = (TimerEventDefinition) b.getEventDefinitions().get(0);
        assertEquals("R3/PT10M", t.getTimeCycle(), msg("Timer_1") + "timeCycle");
        assertEquals("businessCalendar", t.getCalendarName(), msg("Timer_1") + "businessCalendarName");
        assertEquals("2030-01-01T00:00:00Z", t.getEndDate(),
                msg("Timer_1") + "endDate (editor writes it on timeCycle; see the endDate location probe)");
    }

    /**
     * Informational probe for the open question of where this engine reads endDate: the editor's location
     * (attribute on timeCycle) against the alternative (attribute on timerEventDefinition). Prints both results.
     */
    @Test
    void timerEndDateLocationProbe() {
        String edited = new String(xml, StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("<bpmn2:timeCycle ([\\w.-]+):endDate=\"([^\"]*)\"").matcher(edited);
        assertTrue(m.find(), msg("Timer_1") + "editor did not write endDate on timeCycle");
        String prefix = m.group(1);
        String date = m.group(2);
        String alt = edited.replace(m.group(0), "<bpmn2:timeCycle")
                .replace("<bpmn2:timerEventDefinition id=\"TimerDef_1\">",
                        "<bpmn2:timerEventDefinition id=\"TimerDef_1\" " + prefix + ":endDate=\"" + date + "\">");
        BpmnModel altModel = parse(alt.getBytes(StandardCharsets.UTF_8), false);
        Process altProcess = altModel.getMainProcess();
        TimerEventDefinition altTimer = (TimerEventDefinition) ((BoundaryEvent) altProcess.getFlowElements().stream()
                .filter(f -> "Timer_1".equals(f.getId())).findFirst().orElseThrow()).getEventDefinitions().get(0);
        System.out.println("[probe] " + msg("Timer_1") + "endDate on timeCycle -> "
                + ((TimerEventDefinition) el("Timer_1", BoundaryEvent.class).getEventDefinitions().get(0)).getEndDate()
                + "; endDate on timerEventDefinition -> " + altTimer.getEndDate());
    }

    @Test
    void multiInstanceLoopOnUserTask() {
        MultiInstanceLoopCharacteristics mi = el("Multi_1", UserTask.class).getLoopCharacteristics();
        assertNotNull(mi, msg("Multi_1") + "multi-instance characteristics");
        assertFalse(mi.isSequential(), msg("Multi_1") + "isSequential=false");
        assertEquals("3", mi.getLoopCardinality(), msg("Multi_1") + "loopCardinality");
        assertEquals("${nrOfCompletedInstances/nrOfInstances >= 0.5}", mi.getCompletionCondition(),
                msg("Multi_1") + "completionCondition");
        assertEquals("${reviewers}", mi.getInputDataItem(), msg("Multi_1") + "collection");
        assertEquals("reviewer", mi.getElementVariable(), msg("Multi_1") + "elementVariable");
    }

    /**
     * The engines keep the errorRef id on the boundary event and resolve it through BpmnModel.getErrors()
     * (id to errorCode) at deploy and run time. Both halves are asserted.
     */
    @Test
    void errorBoundaryReferencesTheErrorDefinition() {
        ErrorEventDefinition err = (ErrorEventDefinition) el("Err_1", BoundaryEvent.class).getEventDefinitions().get(0);
        Object onBoundary = Versions.atLeast(V, "9.0.0") ? Versions.call(err, "getErrorRef")
                : Versions.call(err, "getErrorCode");
        assertEquals("Err_Bad", onBoundary, msg("Err_1") + "errorRef kept on the boundary event");
        assertNotNull(model.getErrors(), msg("Err_1") + "BpmnModel.getErrors() is null");
        assertTrue(model.getErrors().containsKey("Err_Bad"), msg("Err_1") + "getErrors() has no Err_Bad: " + model.getErrors().keySet());
        assertEquals("E_BAD", Versions.errorCodeOf(model.getErrors().get("Err_Bad")),
                msg("Err_1") + "getErrors().get(Err_Bad) resolves to the error code");
    }

    @Test
    void terminateEndEventTerminatesAll() {
        EndEvent e = el("End_Terminate", EndEvent.class);
        TerminateEventDefinition t = (TerminateEventDefinition) e.getEventDefinitions().get(0);
        assertTrue(t.isTerminateAll(), msg("End_Terminate") + "terminateAll");
    }

    // ------------------------------------------------------------------ round trip

    @Test
    void convertToXmlAndReparseKeepsTheValues() {
        byte[] out = new BpmnXMLConverter().convertToXML(model);
        assertNotNull(out, msg("process") + "convertToXML returned null");
        BpmnModel again = parse(out, false);
        assertEquals(facts(model), facts(again), msg("process") + "values changed after convertToXML and re-parse");
    }

    /** Engine-model facts compared across the round trip. */
    private static List<String> facts(BpmnModel m) {
        Process p = m.getMainProcess();
        List<String> out = new ArrayList<>();
        out.add("starters=" + p.getCandidateStarterUsers() + "/" + p.getCandidateStarterGroups());
        out.add("processListeners=" + p.getExecutionListeners().size() + " events=" + p.getEventListeners().size());
        for (FlowElement e : p.getFlowElements()) {
            String s = e.getId() + ":" + e.getClass().getSimpleName();
            if (e instanceof ServiceTask t) {
                s += ":" + t.getImplementationType() + "=" + t.getImplementation() + ":fields=" + t.getFieldExtensions().size()
                        + ":listeners=" + t.getExecutionListeners().size();
            } else if (e instanceof UserTask u) {
                s += ":assignee=" + u.getAssignee() + ":forms=" + u.getFormProperties().size()
                        + ":taskListeners=" + u.getTaskListeners().size();
            } else if (e instanceof CallActivity c) {
                s += ":called=" + c.getCalledElement() + ":in=" + c.getInParameters().size();
            } else if (e instanceof BoundaryEvent b) {
                s += ":attached=" + b.getAttachedToRef().getId();
            }
            out.add(s);
        }
        return out.stream().sorted().collect(Collectors.toList());
    }
}
