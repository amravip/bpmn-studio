package com.bpmnstudio.engine.compat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.BooleanField;
import com.bpmnstudio.core.properties.PropertyField.ChoiceField;
import com.bpmnstudio.core.properties.PropertyField.ClassField;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.template.BpmnTemplates;
import com.bpmnstudio.core.template.BpmnTemplates.TemplateType;
import com.bpmnstudio.runtime.api.ITargetRuntime;

/**
 * Produces the BPMN XML that BPMN Studio's Activiti or Flowable editing writes. Bare BPMN elements come from a
 * string template (the same skeleton as {@link BpmnTemplates}); every engine extension is written through the
 * runtime's property sections on a real {@link CommandStack}, so the XML is exactly what the editor saves.
 *
 * Fields are looked up by label. A section is preferred when its id matches one of the given aliases, and
 * the label search falls back to every section of the element. This keeps the harness working when a section
 * is renamed (for example the call activity section, now "callInstance").
 */
final class EditedBpmn {

    static final String PROCESS_ID = "Compat_Process";

    private final ITargetRuntime rt;
    private final String prefix;
    private final boolean flowable;
    private final BpmnDocument doc;
    private final CommandStack stack = new CommandStack();

    private EditedBpmn(ITargetRuntime rt, boolean flowable, String xml) throws IOException {
        this.rt = rt;
        this.flowable = flowable;
        this.prefix = flowable ? "flowable" : "activiti";
        this.doc = BpmnDocument.fromString(xml);
    }

    /** Returns the saved XML for a diagram edited with the given runtime. */
    static String build(ITargetRuntime rt, boolean flowable) throws IOException {
        String xml = BpmnTemplates.create(TemplateType.EMPTY_PROCESS, PROCESS_ID, "Compat", true,
                rt.getNewDiagramTargetNamespace(), rt.getVendorNamespaces());
        xml = xml.replace("<bpmn2:startEvent id=\"StartEvent_1\" name=\"Start\"/>", body(flowable));
        xml = xml.replace("<bpmn2:process ", "<bpmn2:error id=\"Err_Bad\" name=\"Bad\" errorCode=\"E_BAD\"/>\n"
                + "  <bpmn2:process ");
        EditedBpmn e = new EditedBpmn(rt, flowable, xml);
        e.applyEdits();
        e.applyLayoutQuickFixes();
        return new String(e.doc.toBytes(), StandardCharsets.UTF_8);
    }

    /** Quick fixes applied by the last {@link #build}, as {@code ruleId@elementId}. */
    static final List<String> APPLIED_FIXES = new java.util.ArrayList<>();

    /**
     * Applies the editor's quick fixes for parser-layout warnings, as a user would before deploying: the compact
     * multi-instance end tag that Activiti 9's parser misreads. Engine semantics are never changed by these.
     */
    private void applyLayoutQuickFixes() {
        APPLIED_FIXES.clear();
        for (var validator : rt.getValidators()) {
            for (var issue : validator.validate(doc)) {
                if (issue.ruleId().endsWith(".multiInstance.compactEndTag")) {
                    for (var fix : rt.getQuickFixes(issue)) {
                        stack.execute(fix.createCommand(doc, issue));
                        APPLIED_FIXES.add(issue.ruleId() + "@" + issue.elementId());
                    }
                }
            }
        }
    }

    /** Bare BPMN only: no engine attributes, namespaces or extension elements. */
    private static String body(boolean flowable) {
        StringBuilder b = new StringBuilder();
        b.append("""
                <bpmn2:startEvent id="Start_1" name="Start"><bpmn2:outgoing>Flow_1</bpmn2:outgoing></bpmn2:startEvent>
                <bpmn2:serviceTask id="Svc_Class" name="Class service"><bpmn2:incoming>Flow_1</bpmn2:incoming><bpmn2:outgoing>Flow_2</bpmn2:outgoing></bpmn2:serviceTask>
                <bpmn2:boundaryEvent id="Timer_1" name="Timeout" attachedToRef="Svc_Class"><bpmn2:timerEventDefinition id="TimerDef_1"><bpmn2:timeCycle>R3/PT10M</bpmn2:timeCycle></bpmn2:timerEventDefinition></bpmn2:boundaryEvent>
                <bpmn2:serviceTask id="Svc_Delegate" name="Delegate"><bpmn2:incoming>Flow_2</bpmn2:incoming><bpmn2:outgoing>Flow_3</bpmn2:outgoing></bpmn2:serviceTask>
                <bpmn2:boundaryEvent id="Err_1" name="Error" attachedToRef="Svc_Delegate"><bpmn2:errorEventDefinition id="ErrDef_1" errorRef="Err_Bad"/></bpmn2:boundaryEvent>
                <bpmn2:serviceTask id="Svc_Expr" name="Expression"><bpmn2:incoming>Flow_3</bpmn2:incoming><bpmn2:outgoing>Flow_4</bpmn2:outgoing></bpmn2:serviceTask>
                <bpmn2:userTask id="User_1" name="Review"><bpmn2:incoming>Flow_4</bpmn2:incoming><bpmn2:outgoing>Flow_5</bpmn2:outgoing></bpmn2:userTask>
                <bpmn2:scriptTask id="Script_1" name="Script" scriptFormat="groovy"><bpmn2:incoming>Flow_5</bpmn2:incoming><bpmn2:outgoing>Flow_6</bpmn2:outgoing><bpmn2:script>execution.setVariable('scripted', 1)</bpmn2:script></bpmn2:scriptTask>
                <bpmn2:callActivity id="Call_1" name="Sub" calledElement="SubProcess_1"><bpmn2:incoming>Flow_6</bpmn2:incoming><bpmn2:outgoing>Flow_7</bpmn2:outgoing></bpmn2:callActivity>
                <bpmn2:userTask id="Multi_1" name="Review all"><bpmn2:incoming>Flow_7</bpmn2:incoming><bpmn2:outgoing>Flow_8</bpmn2:outgoing><bpmn2:multiInstanceLoopCharacteristics isSequential="false"><bpmn2:loopCardinality>3</bpmn2:loopCardinality><bpmn2:completionCondition>${nrOfCompletedInstances/nrOfInstances &gt;= 0.5}</bpmn2:completionCondition></bpmn2:multiInstanceLoopCharacteristics></bpmn2:userTask>
                <bpmn2:endEvent id="End_1" name="End"><bpmn2:incoming>Flow_8</bpmn2:incoming></bpmn2:endEvent>
                <bpmn2:endEvent id="End_Terminate" name="Stop all"><bpmn2:terminateEventDefinition id="TermDef_1"/></bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Svc_Class"/>
                <bpmn2:sequenceFlow id="Flow_2" sourceRef="Svc_Class" targetRef="Svc_Delegate"/>
                <bpmn2:sequenceFlow id="Flow_3" sourceRef="Svc_Delegate" targetRef="Svc_Expr"/>
                <bpmn2:sequenceFlow id="Flow_4" sourceRef="Svc_Expr" targetRef="User_1"/>
                <bpmn2:sequenceFlow id="Flow_5" sourceRef="User_1" targetRef="Script_1"/>
                <bpmn2:sequenceFlow id="Flow_6" sourceRef="Script_1" targetRef="Call_1"/>
                <bpmn2:sequenceFlow id="Flow_7" sourceRef="Call_1" targetRef="Multi_1"/>
                <bpmn2:sequenceFlow id="Flow_8" sourceRef="Multi_1" targetRef="End_1"/>
                """);
        if (flowable) {
            b.append("<bpmn2:serviceTask id=\"Svc_Http\" name=\"HTTP\"/>\n");
        }
        return b.toString();
    }

    private void applyEdits() {
        // process
        text("Compat_Process", "Candidate starter users", "kermit,gonzo", "process");
        text("Compat_Process", "Candidate starter groups", "managers", "process");
        rows("Compat_Process", "Execution listeners", List.of(
                new Row(Map.of("event", "start", "type", "class", "class", "com.acme.ProcessStart"),
                        List.of(new Row(Map.of("name", "mode", "kind", "string", "value", "fast")))),
                new Row(Map.of("event", "end", "type", "expression", "expression", "${audit.end(execution)}",
                        "onTransaction", "committed"))), "listeners");
        rows("Compat_Process", "Event listeners", List.of(
                new Row(Map.of("events", "TASK_CREATED,TASK_COMPLETED", "entityType", "task",
                        "class", "com.acme.TaskEvents")),
                new Row(Map.of("events", "ENTITY_CREATED", "entityType", "process", "throwEvent", "signal",
                        "signalName", "processStarted"))), "eventListeners");

        // start event
        text("Start_1", "Initiator variable", "initiator", "startEvent");
        text("Start_1", "Form key", "startForm", "startEvent");

        // service task with a Java class, four field-injection forms and a skip expression
        cls("Svc_Class", "Java class", "com.acme.OrderDelegate");
        rows("Svc_Class", "Field injection", List.of(
                new Row(Map.of("name", "a", "kind", "string", "value", "one")),
                new Row(Map.of("name", "b", "kind", "expression", "value", "${two}")),
                new Row(Map.of("name", "c", "kind", "string", "value", "line1\nline2"))), "fields");
        text("Svc_Class", "Skip expression", "${skipIt}", "implementation");
        rows("Svc_Class", "Execution listeners", List.of(
                new Row(Map.of("event", "start", "type", "class", "class", "com.acme.Start")),
                new Row(Map.of("event", "end", "type", "expression", "expression", "${audit.end()}",
                        "onTransaction", "committed"))), "listeners");
        bool("Svc_Class", "Asynchronous", true, "async");
        bool("Svc_Class", "Exclusive", false, "async");
        text("Svc_Class", "Failed job retry", "R5/PT7M", "async");
        rows("Svc_Class", "Exception mapping", List.of(
                new Row(Map.of("errorCode", "E1", "includeChildExceptions", "true", "class", "com.acme.BadInput"))),
                "errorMapping");
        if (flowable) {
            bool("Svc_Class", "Async leave", true, "async");
        }

        // timer boundary event with a cycle, end date and business calendar
        text("Timer_1", "Business calendar", "businessCalendar", "timer");
        text("Timer_1", "End date", "2030-01-01T00:00:00Z", "timer");

        // delegate expression task
        text("Svc_Delegate", "Delegate expression", "${orderDelegate}", "implementation");

        // error boundary event (variables are a Flowable-only feature)
        if (flowable) {
            text("Err_1", "Error variable name", "caughtError", "errorVariables");
            bool("Err_1", "Error variable local scope", true, "errorVariables");
        }

        // expression task with a result variable
        text("Svc_Expr", "Expression", "${orders.approve(execution)}", "implementation");
        text("Svc_Expr", "Result variable", "approval", "implementation");

        if (flowable) {
            choice("Svc_Http", "Implementation type", "http", "implementation");
            text("Svc_Http", "requestMethod", "GET", "builtin");
            text("Svc_Http", "requestUrl", "https://example.org/orders", "builtin");
            bool("Svc_Http", "Triggerable", true, "implementation");
        }

        // user task
        text("User_1", "Assignee", "${initiator}", "userTask");
        text("User_1", "Candidate users", "kermit,gonzo", "userTask");
        text("User_1", "Candidate groups", "managers", "userTask");
        text("User_1", "Due date", "PT2H", "userTask");
        text("User_1", "Priority", "50", "userTask");
        text("User_1", "Form key", "reviewForm", "userTask");
        text("User_1", "Category", "finance", "userTask");
        text("User_1", "Owner", "fozzie", "userTask");
        rows("User_1", "Form properties", List.of(
                new Row(Map.of("id", "decision", "name", "Decision", "type", "enum", "required", "true",
                        "readable", "true", "writable", "true"),
                        List.of(new Row(Map.of("id", "yes", "name", "Yes")),
                                new Row(Map.of("id", "no", "name", "No")))),
                new Row(Map.of("id", "due", "name", "Due", "type", "date", "datePattern", "dd-MM-yyyy",
                        "readable", "true", "writable", "false"))), "formProperties");
        rows("User_1", "Task listeners", List.of(
                new Row(Map.of("event", "create", "type", "class", "class", "com.acme.TaskCreate")),
                new Row(Map.of("event", "assignment", "type", "expression", "expression", "${assigner.assign(task)}")),
                new Row(Map.of("event", "complete", "type", "class", "class", "com.acme.TaskComplete"))),
                "taskListeners");

        // script task
        text("Script_1", "Result variable", "scriptResult", "scriptTask");
        bool("Script_1", "Auto-store variables", true, "scriptTask");

        // call activity (section renamed from "callActivity" to "callInstance"; looked up by label)
        text("Call_1", "Business key", "${orderId}", "callInstance", "callActivity");
        bool("Call_1", "Inherit variables", true, "callInstance", "callActivity");
        rows("Call_1", "Input mappings", List.of(
                new Row(Map.of("source", "orderId", "target", "id")),
                new Row(Map.of("sourceExpression", "${order.total}", "target", "total"))), "callIn");
        rows("Call_1", "Output mappings", List.of(
                new Row(Map.of("source", "result", "target", "approved"))), "callOut");

        // multi-instance user task
        text("Multi_1", "Collection", "${reviewers}", "multiInstance");
        text("Multi_1", "Element variable", "reviewer", "multiInstance");

        // terminate end event
        bool("End_Terminate", "Terminate all", true, "terminate");

        // sequence flow listeners with a nested field
        rows("Flow_1", "Execution listeners", List.of(
                new Row(Map.of("event", "take", "type", "class", "class", "com.acme.Take"),
                        List.of(new Row(Map.of("name", "mode", "kind", "string", "value", "fast")))),
                new Row(Map.of("event", "take", "type", "expression", "expression", "${audit.log()}"))), "listeners");
    }

    // ------------------------------------------------------------------ helpers

    private List<PropertySection> sections(String elementId) {
        return rt.getPropertySections(doc, elementId);
    }

    /** Finds a field by label; the preferred suffixes (section ids without the engine prefix) are searched first. */
    private PropertyField find(String elementId, String label, String... preferredSuffixes) {
        List<PropertySection> all = sections(elementId);
        for (String suffix : preferredSuffixes) {
            for (PropertySection s : all) {
                if (s.id().equals(prefix + "." + suffix)) {
                    for (PropertyField f : s.fields()) {
                        if (label.equals(label(f))) {
                            return f;
                        }
                    }
                }
            }
        }
        for (PropertySection s : all) {
            for (PropertyField f : s.fields()) {
                if (label.equals(label(f))) {
                    return f;
                }
            }
        }
        throw new AssertionError(prefix + " editing: no field '" + label + "' on " + elementId + " in sections "
                + all.stream().map(PropertySection::id).toList());
    }

    private static String label(PropertyField f) {
        return switch (f) {
            case TextField t -> t.label();
            case BooleanField b -> b.label();
            case ChoiceField c -> c.label();
            case ClassField c -> c.label();
            case TableField t -> t.label();
            default -> null;
        };
    }

    private void apply(ICommand cmd, String what) {
        if (cmd == null) {
            throw new IllegalStateException("setter made no change: " + what);
        }
        stack.execute(cmd);
    }

    private void text(String elementId, String label, String value, String... suffixes) {
        TextField f = (TextField) find(elementId, label, suffixes);
        apply(f.setter().apply(value), elementId + " " + label);
    }

    private void bool(String elementId, String label, boolean value, String... suffixes) {
        BooleanField f = (BooleanField) find(elementId, label, suffixes);
        apply(f.setter().apply(value), elementId + " " + label);
    }

    private void choice(String elementId, String label, String value, String... suffixes) {
        ChoiceField f = (ChoiceField) find(elementId, label, suffixes);
        apply(f.setter().apply(value), elementId + " " + label);
    }

    private void cls(String elementId, String label, String value, String... suffixes) {
        ClassField f = (ClassField) find(elementId, label, suffixes);
        apply(f.setter().apply(value), elementId + " " + label);
    }

    private void rows(String elementId, String label, List<Row> rows, String... suffixes) {
        TableField f = (TableField) find(elementId, label, suffixes);
        apply(f.setter().apply(rows), elementId + " " + label);
    }
}
