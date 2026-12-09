package com.bpmnstudio.runtime.activitifamily;

import static com.bpmnstudio.runtime.activitifamily.FamilyXml.attr;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.extChildren;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.key;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.kids;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.newVendor;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.norm;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.putAttr;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.putQAttr;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.qAttr;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.setText;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.ElementEditCommand;
import com.bpmnstudio.core.properties.ExpressionFeedback;
import com.bpmnstudio.core.properties.ExtensionElements;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.BooleanField;
import com.bpmnstudio.core.properties.PropertyField.ChoiceField;
import com.bpmnstudio.core.properties.PropertyField.ClassField;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.ColumnKind;
import com.bpmnstudio.core.properties.PropertyField.NestedTable;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertyField.TextHints;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.properties.TimerExpressions;

/**
 * Builds the Activiti/Flowable property sections for one element. Sections are rebuilt on every refresh
 * from the live DOM, so nothing here caches an element. Every setter is one undoable
 * {@link ElementEditCommand} on the element (or on a child of it).
 */
final class ActivitiFamilySections {

    static final Set<String> SERVICE_LIKE = Set.of("serviceTask", "sendTask", "businessRuleTask");
    static final Set<String> ACTIVITY_LIKE = Set.of("task", "serviceTask", "sendTask", "receiveTask", "userTask",
            "manualTask", "businessRuleTask", "scriptTask", "callActivity", "subProcess", "transaction",
            "adHocSubProcess");
    static final Set<String> EVENT_LIKE = Set.of("startEvent", "intermediateCatchEvent", "boundaryEvent",
            "endEvent", "intermediateThrowEvent");
    static final Set<String> GATEWAY_LIKE = Set.of("exclusiveGateway", "inclusiveGateway", "parallelGateway",
            "eventBasedGateway", "complexGateway");
    static final Set<String> FLOW_NODE_LIKE = union(ACTIVITY_LIKE, EVENT_LIKE, GATEWAY_LIKE);

    /** Vendor attribute names that only Flowable understands (used by the dialect validator). */
    static final Set<String> FLOWABLE_ONLY_ATTRS = Set.of("triggerable", "useLocalScopeForResultVariable",
            "storeResultVariableAsTransient", "asyncLeave", "asyncLeaveExclusive", "taskIdVariableName",
            "taskCompleterVariableName", "formFieldValidation", "errorVariableName", "errorVariableLocalScope",
            "errorVariableTransient", "calledElementType", "sameDeployment", "fallbackToDefaultTenant",
            "processInstanceName", "idVariableName", "completeAsync");

    /** Built-in task fields that hold a true/false flag. Blank, "true" and "false" show as a checkbox. */
    private static final Set<String> BOOLEAN_BUILTINS = Set.of("wait", "redirectError", "cleanEnv",
            "disallowRedirects", "ignoreException", "saveRequestVariables", "saveResponseParameters",
            "saveResponseParametersTransient", "saveResponseVariableAsJson");
    static final List<String> MAIL_FIELDS = List.of("to", "from", "subject", "cc", "bcc", "charset", "html",
            "text", "htmlVar", "textVar", "ignoreException", "exceptionVariableName");
    static final List<String> SHELL_FIELDS = List.of("command", "arg1", "arg2", "arg3", "arg4", "arg5", "wait",
            "redirectError", "cleanEnv", "outputVariable", "errorCodeVariable", "directory");
    static final List<String> HTTP_FIELDS = List.of("requestMethod", "requestUrl", "requestHeaders",
            "requestBody", "requestTimeout", "disallowRedirects", "failStatusCodes", "handleStatusCodes",
            "ignoreException", "saveRequestVariables", "saveResponseParameters", "saveResponseParametersTransient",
            "saveResponseVariableAsJson", "resultVariablePrefix");

    private static final Set<String> IMPL_ATTRS = Set.of("class", "delegateExpression", "expression", "type", "topic");
    private static final Set<String> IMPL_RESERVED = Set.of("", "class", "delegateExpression", "expression");
    /** Expression fields: monospace, with the unbalanced-brace check. */
    private static final TextHints EXPRESSION_HINTS = new TextHints(0, true, ExpressionFeedback::braces);
    private static final List<String> EXEC_EVENTS_FOR_NODES = List.of("start", "end");
    private static final List<String> TASK_EVENTS = List.of("create", "assignment", "complete", "delete");
    private static final Function<Element, Element> SELF = e -> e;

    private static final List<Column> FIELD_COLUMNS = List.of(
            new Column("name", "Name", "Field name.", ColumnKind.TEXT, List.of(), List.of(), true, true, null, Set.of()),
            new Column("kind", "Kind", "Literal string or expression.", ColumnKind.CHOICE,
                    List.of(new Choice("string", "String"), new Choice("expression", "Expression")),
                    List.of(), false, true, null, Set.of()),
            new Column("value", "Value", "Value of the field. Multi-line values are written as CDATA.",
                    ColumnKind.EXPRESSION, List.of(), List.of(), false, true, null, Set.of()));

    private final BpmnDocument doc;
    private final String id;
    private final ActivitiDialect d;

    ActivitiFamilySections(BpmnDocument doc, String id, ActivitiDialect d) {
        this.doc = doc;
        this.id = id;
        this.d = d;
    }

    /** Built-in task field names for a service task type, or empty when the type has none. */
    static List<String> builtinFields(String type, ActivitiDialect d) {
        return switch (type) {
            case "mail" -> MAIL_FIELDS;
            case "shell" -> SHELL_FIELDS;
            case "http" -> d.flowable() ? HTTP_FIELDS : List.of();
            default -> List.of();
        };
    }

    /** All sections for the live element, in display order. Empty when the element is unknown. */
    List<PropertySection> build() {
        Element el = live();
        List<PropertySection> out = new ArrayList<>();
        if (el == null) {
            return out;
        }
        String ln = el.getLocalName();
        if ("process".equals(ln)) {
            out.add(sec("process", "Process starters",
                    text(SELF, "Candidate starter users", "Users allowed to start the process.",
                            "candidateStarterUsers", true, false, "Set candidate starter users"),
                    text(SELF, "Candidate starter groups", "Groups allowed to start the process.",
                            "candidateStarterGroups", true, false, "Set candidate starter groups")));
            out.add(listenerSection(false));
            out.add(eventListenerSection());
            return out;
        }
        if ("sequenceFlow".equals(ln)) {
            out.add(listenerSection(false));
            return out;
        }
        if (!FLOW_NODE_LIKE.contains(ln)) {
            return out;
        }
        if ("startEvent".equals(ln)) {
            out.add(sec("startEvent", "Start event",
                    text(SELF, "Initiator variable", "Variable that receives the user who started the process.",
                            "initiator", true, false, "Set initiator variable"),
                    text(SELF, "Form key", "Key of the start form.", "formKey", true, false, "Set form key")));
            out.add(formPropertySection());
        }
        if (SERVICE_LIKE.contains(ln)) {
            out.addAll(implementationSections(el));
        }
        if ("userTask".equals(ln)) {
            out.add(userTaskSection());
            out.add(formPropertySection());
        }
        if ("scriptTask".equals(ln)) {
            out.add(sec("scriptTask", "Script task",
                    text(SELF, "Result variable", "Variable that receives the script result.", "resultVariable",
                            true, false, "Set result variable"),
                    bool(SELF, "Auto-store variables", "Store script variables back into the process.",
                            "autoStoreVariables", true, false, "Set auto-store variables")));
        }
        if ("callActivity".equals(ln)) {
            out.addAll(callActivitySections());
        }
        if (BpmnXml.findChild(el, "multiInstanceLoopCharacteristics") != null) {
            out.add(multiInstanceSection());
        }
        if (EVENT_LIKE.contains(ln) && BpmnXml.findChild(el, "timerEventDefinition") != null) {
            out.add(timerSection());
        }
        if ("endEvent".equals(ln) && BpmnXml.findChild(el, "terminateEventDefinition") != null) {
            out.add(sec("terminate", "Terminate",
                    bool(child("terminateEventDefinition"), "Terminate all",
                            "Terminate all process instances, not only this one.", "terminateAll", true, false,
                            "Set terminate all"),
                    bool(child("terminateEventDefinition"), "Terminate multi-instance",
                            "Terminate all instances of a multi-instance activity.", "terminateMultiInstance", true,
                            false, "Set terminate multi-instance")));
        }
        if ("intermediateThrowEvent".equals(ln) && BpmnXml.findChild(el, "signalEventDefinition") != null) {
            out.add(sec("signalThrow", "Signal throw",
                    bool(child("signalEventDefinition"), "Asynchronous", "Throw the signal asynchronously.",
                            "async", true, false, "Set signal asynchronous")));
        }
        // Flowable reads these from the errorEventDefinition of an error boundary or error start event.
        if (("boundaryEvent".equals(ln) || "startEvent".equals(ln)) && d.flowable()
                && BpmnXml.findChild(el, "errorEventDefinition") != null) {
            Function<Element, Element> errorDef = child("errorEventDefinition");
            out.add(sec("errorVariables", "Error variables",
                    text(errorDef, "Error variable name", "Variable that receives the caught error.",
                            "errorVariableName", true, false, "Set error variable name"),
                    bool(errorDef, "Error variable local scope", "Store the error variable in local scope.",
                            "errorVariableLocalScope", true, false, "Set error variable local scope"),
                    bool(errorDef, "Error variable transient", "Do not persist the error variable.",
                            "errorVariableTransient", true, false, "Set error variable transient")));
        }
        // Behaviour that applies to every node comes after the element's own settings: async, then listeners.
        if (ACTIVITY_LIKE.contains(ln) || EVENT_LIKE.contains(ln)) {
            out.add(asyncSection());
        }
        if ("userTask".equals(ln)) {
            out.add(listenerSection(true));
        }
        out.add(listenerSection(false));
        return List.copyOf(out);
    }

    // ================================================================ implementation (service-like tasks)

    private List<PropertySection> implementationSections(Element el) {
        List<PropertySection> out = new ArrayList<>();
        String type = implType(el);
        List<Choice> types = new ArrayList<>(List.of(new Choice("", "Not set"),
                new Choice("class", "Java class"), new Choice("delegateExpression", "Delegate expression"),
                new Choice("expression", "Expression"), new Choice("mail", "Mail"), new Choice("shell", "Shell"),
                new Choice("camel", "Camel"), new Choice("mule", "Mule")));
        if (d.flowable()) {
            types.addAll(List.of(new Choice("http", "HTTP"), new Choice("external-worker", "External worker"),
                    new Choice("dmn", "DMN"), new Choice("send-event", "Send event"), new Choice("case", "Case")));
        }
        List<PropertyField> f = new ArrayList<>();
        f.add(new ChoiceField("Implementation type",
                "How the task runs. Switching the type clears the other implementation attributes.", types,
                () -> implType(live()), v -> {
                    Element cur = live();
                    if (cur == null || v == null || v.equals(implType(cur))) {
                        return null;
                    }
                    return edit("Set implementation type", e -> {
                        clearImpl(e);
                        if (!IMPL_RESERVED.contains(v)) {
                            putQAttr(e, d, "type", v);
                        }
                    });
                }));
        if (type.isBlank() || "class".equals(type)) {
            f.add(new ClassField("Java class", "Class implementing " + d.javaDelegateType() + ".",
                    List.of(d.javaDelegateType()), () -> norm(qAttr(live(), d, "class")),
                    implSetter("class", "Set Java class")));
        }
        if (type.isBlank() || "delegateExpression".equals(type)) {
            f.add(text(SELF, "Delegate expression", "Bean expression, for example ${myDelegate}.",
                    "delegateExpression", true, false, null, implSetter("delegateExpression",
                            "Set delegate expression")).withHints(EXPRESSION_HINTS));
        }
        if (type.isBlank() || "expression".equals(type)) {
            f.add(text(SELF, "Expression", "Value or method expression delimited by ${...} or #{...}. Examples: "
                    + "#{orderService.approve(execution)} (method call, receives the execution) or "
                    + "${calculator.total} (bean property). Must not be empty.", "expression",
                    true, false, null, implSetter("expression", "Set expression")).withHints(EXPRESSION_HINTS));
        }
        if (d.flowable() && "external-worker".equals(type)) {
            f.add(text(SELF, "Topic", "External worker topic.", "topic", true, false, "Set topic"));
        }
        f.add(text(SELF, "Result variable", "Variable that receives the result.", "resultVariableName", true, false,
                "Set result variable"));
        f.add(text(SELF, "Skip expression", "Expression that skips the task when true.", "skipExpression", true,
                false, "Set skip expression").withHints(EXPRESSION_HINTS));
        if (d.flowable()) {
            f.add(bool(SELF, "Triggerable", "Wait for a signal before continuing.", "triggerable", true, false,
                    "Set triggerable"));
            f.add(bool(SELF, "Result variable local scope", "Store the result in local scope.",
                    "useLocalScopeForResultVariable", true, false, "Set result variable local scope"));
            f.add(bool(SELF, "Result variable transient", "Store the result as a transient variable.",
                    "storeResultVariableAsTransient", true, false, "Set result variable transient"));
        }
        out.add(sec("implementation", "Implementation", f.toArray(PropertyField[]::new)));
        if (!builtinFields(type, d).isEmpty()) {
            out.add(builtinSection(type));
        }
        // Engines inject fields into delegates (class, delegate expression, built-in types), not into expressions,
        // and map exceptions only for Java delegates. Existing entries are always shown so nothing is hidden.
        boolean delegate = type.isBlank() || "class".equals(type) || "delegateExpression".equals(type);
        if (!"expression".equals(type) || !extChildren(el, d, "field").isEmpty()) {
            out.add(fieldSection(type));
        }
        if ("serviceTask".equals(el.getLocalName())
                && (delegate || !extChildren(el, d, "mapException").isEmpty())) {
            out.add(errorMappingSection());
        }
        return out;
    }

    private PropertySection builtinSection(String type) {
        List<PropertyField> f = new ArrayList<>();
        for (String name : builtinFields(type, d)) {
            String tip = "Built-in " + type + " field '" + name + "'.";
            String value = readBuiltin(live(), name);
            // Engine flags become checkboxes unless the value is an expression, which must stay editable as text.
            if (BOOLEAN_BUILTINS.contains(name) && (value.isBlank() || "true".equals(value) || "false".equals(value))) {
                f.add(new BooleanField(name, tip, () -> "true".equals(readBuiltin(live(), name)),
                        v -> writeBuiltin(name, Boolean.TRUE.equals(v) ? "true" : "")));
                continue;
            }
            boolean multi = "text".equals(name) || "html".equals(name) || "requestBody".equals(name);
            f.add(new TextField(name, tip, multi,
                    () -> readBuiltin(live(), name), v -> writeBuiltin(name, v)));
        }
        String title = switch (type) {
            case "mail" -> "Mail task";
            case "shell" -> "Shell task";
            default -> "HTTP task";
        };
        return sec("builtin", title, f.toArray(PropertyField[]::new));
    }

    private PropertySection fieldSection(String type) {
        Set<String> builtins = new HashSet<>(builtinFields(type, d));
        TableField table = table("Field injection", "Fields injected into the Java class or expression.",
                FIELD_COLUMNS, null, new FieldCodec(true, builtins), "Edit field injection");
        return sec("fields", "Field injection", table);
    }

    private PropertySection errorMappingSection() {
        List<Column> cols = List.of(
                Column.of("errorCode", "Error code", ColumnKind.TEXT, "BPMN error code thrown for the exception."),
                Column.of("includeChildExceptions", "Include children", ColumnKind.BOOLEAN,
                        "Also map subclasses of the exception."),
                Column.of("class", "Exception class", ColumnKind.CLASS, "Java exception class."));
        return sec("errorMapping", "Error mapping", table("Exception mapping",
                "Maps Java exceptions to BPMN errors.", cols, null, new MapCodec(), "Edit error mapping"));
    }

    private String implType(Element el) {
        if (el == null) {
            return "";
        }
        String t = qAttr(el, d, "type");
        if (!t.isBlank()) {
            return t;
        }
        if (el.hasAttributeNS(d.namespaceUri(), "class")) {
            return "class";
        }
        if (el.hasAttributeNS(d.namespaceUri(), "delegateExpression")) {
            return "delegateExpression";
        }
        if (el.hasAttributeNS(d.namespaceUri(), "expression")) {
            return "expression";
        }
        return "";
    }

    private void clearImpl(Element e) {
        for (String local : IMPL_ATTRS) {
            e.removeAttributeNS(d.namespaceUri(), local);
        }
    }

    private Function<String, ICommand> implSetter(String local, String label) {
        return v -> {
            Element cur = live();
            String nv = norm(v);
            if (cur == null || nv.equals(norm(qAttr(cur, d, local)))) {
                return null;
            }
            return edit(label, e -> {
                if (!nv.isBlank()) {
                    clearImpl(e);
                }
                putQAttr(e, d, local, nv);
            });
        };
    }

    // ================================================================ field helpers

    private String readBuiltin(Element el, String name) {
        if (el == null) {
            return "";
        }
        for (Element f : extChildren(el, d, "field")) {
            if (name.equals(attr(f, "name"))) {
                return readField(f)[1];
            }
        }
        return "";
    }

    private ICommand writeBuiltin(String name, String v) {
        Element cur = live();
        String value = norm(v);
        if (cur == null || value.equals(readBuiltin(cur, name))) {
            return null;
        }
        return edit("Set " + name, e -> {
            List<Element> olds = new ArrayList<>();
            for (Element f : extChildren(e, d, "field")) {
                if (name.equals(attr(f, "name"))) {
                    olds.add(f);
                }
            }
            List<Element> out = new ArrayList<>();
            if (!value.isEmpty()) {
                Element f = olds.isEmpty() ? newVendor(e, d, "field") : olds.get(0);
                putAttr(f, "name", name);
                String kind = olds.isEmpty()
                        ? (value.contains("${") || value.contains("#{") ? "expression" : "string")
                        : readField(f)[0];
                writeFieldValue(f, kind, value);
                out.add(f);
            }
            ExtensionElements.replaceVendorGroup(e, olds, out);
        });
    }

    /** {kind, value} of a field element, reading the four XML forms. */
    String[] readField(Element f) {
        if (f.hasAttribute("expression")) {
            return new String[] {"expression", attr(f, "expression")};
        }
        List<Element> expr = kids(f, d, "expression");
        if (!expr.isEmpty()) {
            return new String[] {"expression", FamilyXml.text(expr.get(0))};
        }
        if (f.hasAttribute("stringValue")) {
            return new String[] {"string", attr(f, "stringValue")};
        }
        List<Element> str = kids(f, d, "string");
        if (!str.isEmpty()) {
            return new String[] {"string", FamilyXml.text(str.get(0))};
        }
        return new String[] {"string", ""};
    }

    /** Replaces the value form of a field. Single-line values are attributes, multi-line values a CDATA child. */
    void writeFieldValue(Element f, String kind, String value) {
        f.removeAttribute("stringValue");
        f.removeAttribute("expression");
        for (Element c : kids(f, d, "string")) {
            f.removeChild(c);
        }
        for (Element c : kids(f, d, "expression")) {
            f.removeChild(c);
        }
        if (value.isEmpty()) {
            return;
        }
        boolean expr = "expression".equals(kind);
        if (value.indexOf('\n') < 0 && value.indexOf('\r') < 0) {
            f.setAttribute(expr ? "expression" : "stringValue", value);
        } else {
            Element c = newVendor(f, d, expr ? "expression" : "string");
            setText(c, value);
            f.appendChild(c);
        }
    }

    // ================================================================ listeners

    private PropertySection listenerSection(boolean task) {
        Element el = live();
        String ln = el == null ? "" : el.getLocalName();
        String local = task ? "taskListener" : "executionListener";
        List<Choice> events;
        if (task) {
            events = TASK_EVENTS.stream().map(e -> new Choice(e, e)).toList();
        } else if ("sequenceFlow".equals(ln)) {
            events = List.of(new Choice("take", "take"));
        } else {
            events = EXEC_EVENTS_FOR_NODES.stream().map(e -> new Choice(e, e)).toList();
        }
        String supertype = task ? d.taskListenerType() : d.executionListenerType();
        List<Choice> types = new ArrayList<>(List.of(new Choice("class", "Java class"),
                new Choice("delegateExpression", "Delegate expression"), new Choice("expression", "Expression")));
        List<Column> cols = new ArrayList<>();
        cols.add(new Column("event", "Event", "Event that runs the listener.", ColumnKind.CHOICE, events,
                List.of(), true, true, null, Set.of()));
        if (d.flowable()) {
            types.add(new Choice("script", "Script"));
        }
        cols.add(new Column("type", "Type", "How the listener is implemented.", ColumnKind.CHOICE, types,
                List.of(), true, true, null, Set.of()));
        cols.add(new Column("class", "Java class", "Class implementing " + supertype + ".", ColumnKind.CLASS,
                List.of(), List.of(supertype), true, true, "type", Set.of("class")));
        cols.add(new Column("expression", "Expression", "Expression or delegate bean for the listener.",
                ColumnKind.EXPRESSION, List.of(), List.of(), true, true, "type",
                Set.of("expression", "delegateExpression")));
        if (d.flowable()) {
            cols.add(new Column("scriptLanguage", "Script language", "Language of the script, for example groovy.",
                    ColumnKind.TEXT, List.of(), List.of(), false, false, "type", Set.of("script")));
            cols.add(new Column("script", "Script", "Script source.", ColumnKind.TEXT, List.of(), List.of(), false,
                    false, "type", Set.of("script")));
        }
        if (!task) {
            cols.add(new Column("onTransaction", "Transaction phase", "When the listener runs in the transaction.",
                    ColumnKind.CHOICE, List.of(new Choice("", "Default"), new Choice("before-commit", "Before commit"),
                    new Choice("committed", "Committed"), new Choice("rolled-back", "Rolled back")), List.of(),
                    false, false, null, Set.of()));
        }
        String title = task ? "Task listeners" : "Execution listeners";
        return sec(task ? "taskListeners" : "listeners", title, table(title, "Listeners run in document order.",
                cols, new NestedTable("Injected fields", FIELD_COLUMNS), new ListenerCodec(local),
                "Edit " + title.toLowerCase()));
    }

    private PropertySection eventListenerSection() {
        List<String> names = List.of("events", "entityType", "class", "delegateExpression", "throwEvent",
                "signalName", "messageName", "errorCode");
        List<Column> cols = List.of(
                Column.of("events", "Events", ColumnKind.TEXT, "Comma-separated engine events, for example TASK_CREATED."),
                Column.of("entityType", "Entity type", ColumnKind.TEXT, "Entity the events belong to, for example task."),
                new Column("class", "Java class", "Class implementing " + d.eventListenerType() + ".",
                        ColumnKind.CLASS, List.of(), List.of(d.eventListenerType()), false, true, null, Set.of()),
                Column.of("delegateExpression", "Delegate expression", ColumnKind.EXPRESSION,
                        "Bean expression of the listener."),
                new Column("throwEvent", "Throw event", "Throw a BPMN event instead of calling a class.",
                        ColumnKind.CHOICE, List.of(new Choice("", "None"), new Choice("signal", "Signal"),
                        new Choice("message", "Message"), new Choice("error", "Error")), List.of(), false, true,
                        null, Set.of()),
                new Column("signalName", "Signal name", "Signal to throw.", ColumnKind.TEXT, List.of(), List.of(),
                        false, false, "throwEvent", Set.of("signal")),
                new Column("messageName", "Message name", "Message to throw.", ColumnKind.TEXT, List.of(), List.of(),
                        false, false, "throwEvent", Set.of("message")),
                new Column("errorCode", "Error code", "Error code to throw.", ColumnKind.TEXT, List.of(), List.of(),
                        false, false, "throwEvent", Set.of("error")));
        Codec codec = new Codec() {
            @Override
            List<Element> originals(Element owner) {
                return extChildren(owner, d, "eventListener");
            }

            @Override
            Element create(Element owner) {
                return newVendor(owner, d, "eventListener");
            }

            @Override
            Map<String, String> cells(Element e) {
                Map<String, String> c = new HashMap<>();
                for (String k : names) {
                    c.put(k, attr(e, k));
                }
                return c;
            }

            @Override
            void update(Element e, Row row) {
                for (String k : names) {
                    putAttr(e, k, row.get(k));
                }
            }
        };
        return sec("eventListeners", "Engine event listeners",
                table("Event listeners", "Engine event listeners declared on the process.", cols, null, codec,
                        "Edit event listeners"));
    }

    /** Execution and task listeners (direct vendor children of extensionElements). */
    private final class ListenerCodec extends Codec {
        private final String local;

        ListenerCodec(String local) {
            this.local = local;
        }

        @Override
        List<Element> originals(Element owner) {
            return extChildren(owner, d, local);
        }

        @Override
        Element create(Element owner) {
            return newVendor(owner, d, local);
        }

        @Override
        Map<String, String> cells(Element e) {
            String type = listenerType(e);
            Map<String, String> c = new HashMap<>();
            c.put("event", attr(e, "event"));
            c.put("type", type);
            c.put("class", "class".equals(type) ? attr(e, "class") : "");
            c.put("expression", switch (type) {
                case "delegateExpression" -> attr(e, "delegateExpression");
                case "expression" -> attr(e, "expression");
                default -> "";
            });
            c.put("onTransaction", attr(e, "onTransaction"));
            List<Element> scripts = kids(e, d, "script");
            c.put("scriptLanguage", scripts.isEmpty() ? "" : attr(scripts.get(0), "language"));
            c.put("script", scripts.isEmpty() ? "" : FamilyXml.text(scripts.get(0)));
            return c;
        }

        @Override
        List<Row> nested(Element e) {
            return rowsOf(new FieldCodec(false, Set.of()), e);
        }

        private String listenerType(Element e) {
            if ("script".equals(attr(e, "type"))) {
                return "script";
            }
            if (e.hasAttribute("class")) {
                return "class";
            }
            if (e.hasAttribute("delegateExpression")) {
                return "delegateExpression";
            }
            return e.hasAttribute("expression") ? "expression" : "";
        }

        @Override
        void update(Element e, Row row) {
            putAttr(e, "event", row.get("event"));
            putAttr(e, "onTransaction", row.get("onTransaction"));
            String type = row.get("type");
            e.removeAttribute("class");
            e.removeAttribute("expression");
            e.removeAttribute("delegateExpression");
            e.removeAttribute("type");
            switch (type) {
                case "class" -> putAttr(e, "class", row.get("class"));
                case "delegateExpression" -> putAttr(e, "delegateExpression", row.get("expression"));
                case "expression" -> putAttr(e, "expression", row.get("expression"));
                case "script" -> putAttr(e, "type", "script");
                default -> {
                }
            }
            for (Element s : kids(e, d, "script")) {
                e.removeChild(s);
            }
            if ("script".equals(type) && !row.get("script").isBlank()) {
                Element s = newVendor(e, d, "script");
                putAttr(s, "language", row.get("scriptLanguage"));
                setText(s, row.get("script"));
                e.appendChild(s);
            }
            FieldCodec fields = new FieldCodec(false, Set.of());
            List<Element> olds = fields.originals(e);
            ExtensionElements.replaceGroup(e, olds, FamilyXml.rewrite(olds, row.nested(),
                    () -> fields.create(e), fields::update));
        }
    }

    /** Codec for {@code <field>} elements: direct children of extensionElements, or of a listener. */
    private final class FieldCodec extends Codec {
        private final boolean inExt;
        private final Set<String> exclude;

        FieldCodec(boolean inExt, Set<String> exclude) {
            this.inExt = inExt;
            this.exclude = exclude;
        }

        @Override
        List<Element> originals(Element owner) {
            List<Element> all = inExt ? extChildren(owner, d, "field") : kids(owner, d, "field");
            List<Element> out = new ArrayList<>();
            for (Element f : all) {
                if (!exclude.contains(attr(f, "name"))) {
                    out.add(f);
                }
            }
            return out;
        }

        @Override
        Element create(Element owner) {
            return newVendor(owner, d, "field");
        }

        @Override
        Map<String, String> cells(Element f) {
            String[] kv = readField(f);
            Map<String, String> c = new HashMap<>();
            c.put("name", attr(f, "name"));
            c.put("kind", kv[0]);
            c.put("value", kv[1]);
            return c;
        }

        @Override
        void update(Element f, Row row) {
            putAttr(f, "name", row.get("name"));
            String kind = row.get("kind").isBlank() ? "string" : row.get("kind");
            String value = row.get("value");
            String[] cur = readField(f);
            if (!cur[0].equals(kind) || !cur[1].equals(value)) {
                writeFieldValue(f, kind, value);
            }
        }

        @Override
        void place(Element owner, List<Element> olds, List<Element> out) {
            if (inExt) {
                ExtensionElements.replaceVendorGroup(owner, olds, out);
            } else {
                ExtensionElements.replaceGroup(owner, olds, out);
            }
        }
    }

    /** Codec for {@code <mapException>}: errorCode and includeChildExceptions attributes, class as text. */
    private final class MapCodec extends Codec {
        @Override
        List<Element> originals(Element owner) {
            return extChildren(owner, d, "mapException");
        }

        @Override
        Element create(Element owner) {
            return newVendor(owner, d, "mapException");
        }

        @Override
        Map<String, String> cells(Element e) {
            Map<String, String> c = new HashMap<>();
            c.put("errorCode", attr(e, "errorCode"));
            c.put("includeChildExceptions", attr(e, "includeChildExceptions"));
            c.put("class", FamilyXml.text(e).trim());
            return c;
        }

        @Override
        void update(Element e, Row row) {
            putAttr(e, "errorCode", row.get("errorCode"));
            putAttr(e, "includeChildExceptions", row.get("includeChildExceptions"));
            setText(e, row.get("class").trim());
        }
    }

    // ================================================================ user task, form properties

    private PropertySection userTaskSection() {
        List<PropertyField> f = new ArrayList<>(List.of(
                text(SELF, "Assignee", "User who owns the task; supports expressions.", "assignee", true, false,
                        "Set assignee").withHints(EXPRESSION_HINTS),
                text(SELF, "Candidate users", "Comma-separated candidate users.", "candidateUsers", true, false,
                        "Set candidate users"),
                text(SELF, "Candidate groups", "Comma-separated candidate groups.", "candidateGroups", true, false,
                        "Set candidate groups"),
                text(SELF, "Owner", "Owner of the task.", "owner", true, false, "Set owner"),
                text(SELF, "Priority", "Task priority (integer).", "priority", true, false, "Set priority")
                        .withHints(new TextHints(0, false, ExpressionFeedback::wholeNumberOrExpression)),
                text(SELF, "Due date", "Date, ISO-8601 timestamp or duration such as PT30M.", "dueDate", true,
                        false, "Set due date").withHints(new TextHints(0, true,
                                v -> TimerExpressions.checkOptionalDateOrDuration(v, Clock.systemDefaultZone()))),
                text(SELF, "Business calendar", "Business calendar used for due dates.", "businessCalendarName",
                        true, false, "Set business calendar"),
                text(SELF, "Category", "Task category.", "category", true, false, "Set category"),
                text(SELF, "Form key", "Key of the task form.", "formKey", true, false, "Set form key"),
                text(SELF, "Skip expression", "Expression that skips the task when true.", "skipExpression", true,
                        false, "Set skip expression")));
        if (d.flowable()) {
            f.add(text(SELF, "Task id variable", "Variable that receives the task id.", "taskIdVariableName", true,
                    false, "Set task id variable"));
            f.add(text(SELF, "Task completer variable", "Variable that receives the completer.",
                    "taskCompleterVariableName", true, false, "Set task completer variable"));
            // A checkbox for true/false/blank; an expression value stays editable as text so it is never lost.
            Element self = scopeOf(SELF);
            String ffv = self == null ? "" : norm(read(self, "formFieldValidation", true));
            if (ffv.isEmpty() || "true".equals(ffv) || "false".equals(ffv)) {
                f.add(bool(SELF, "Form field validation", "Validate form fields on completion.",
                        "formFieldValidation", true, false, "Set form field validation"));
            } else {
                f.add(text(SELF, "Form field validation", "Validate form fields on completion; true, false or "
                        + "an expression.", "formFieldValidation", true, false, "Set form field validation")
                        .withHints(EXPRESSION_HINTS));
            }
        }
        return sec("userTask", "User task", f.toArray(PropertyField[]::new));
    }

    /** A column edited only in the row dialog, not shown in the table. */
    private static Column hidden(String key, String header, ColumnKind kind, String tooltip) {
        return new Column(key, header, tooltip, kind, List.of(), List.of(), false, false, null, Set.of());
    }

    private PropertySection formPropertySection() {
        List<Choice> types = new ArrayList<>(List.of(new Choice("string", "String"), new Choice("long", "Long"),
                new Choice("boolean", "Boolean"), new Choice("date", "Date"), new Choice("enum", "Enum")));
        if (d.flowable()) {
            types.add(new Choice("double", "Double"));
        }
        List<Column> cols = List.of(
                new Column("id", "Id", "Form property id.", ColumnKind.TEXT, List.of(), List.of(), true, true, null,
                        Set.of()),
                Column.of("name", "Name", ColumnKind.TEXT, "Label shown in the form."),
                new Column("type", "Type", "Property type.", ColumnKind.CHOICE, types, List.of(), false, true, null,
                        Set.of()),
                hidden("variable", "Variable", ColumnKind.TEXT, "Process variable the value maps to."),
                hidden("expression", "Expression", ColumnKind.EXPRESSION, "Expression to read or write."),
                hidden("default", "Default", ColumnKind.TEXT, "Default value."),
                new Column("datePattern", "Date pattern", "Pattern for date values, e.g. dd-MM-yyyy.",
                        ColumnKind.TEXT, List.of(), List.of(), false, false, "type", Set.of("date")),
                new Column("required", "Required", "Value must be provided.", ColumnKind.BOOLEAN, List.of(),
                        List.of(), false, true, null, Set.of()),
                new Column("readable", "Readable", "Shown in the form.", ColumnKind.BOOLEAN, List.of(), List.of(),
                        false, false, null, Set.of()),
                new Column("writable", "Writable", "Editable in the form.", ColumnKind.BOOLEAN, List.of(), List.of(),
                        false, false, null, Set.of()));
        List<Column> enumCols = List.of(
                new Column("id", "Value id", null, ColumnKind.TEXT, List.of(), List.of(), true, true, null, Set.of()),
                new Column("name", "Value name", null, ColumnKind.TEXT, List.of(), List.of(), false, true, null,
                        Set.of()));
        return sec("formProperties", "Form properties", table("Form properties",
                "Form fields of the task or start event.", cols, new NestedTable("Enum values", enumCols),
                new FormPropertyCodec(), "Edit form properties"));
    }

    private final class FormPropertyCodec extends Codec {
        private final List<String> names = List.of("id", "name", "type", "variable", "expression", "default",
                "datePattern", "required", "readable", "writable");

        @Override
        List<Element> originals(Element owner) {
            return extChildren(owner, d, "formProperty");
        }

        @Override
        Element create(Element owner) {
            return newVendor(owner, d, "formProperty");
        }

        @Override
        Map<String, String> cells(Element e) {
            Map<String, String> c = new HashMap<>();
            for (String k : names) {
                c.put(k, attr(e, k));
            }
            return c;
        }

        @Override
        List<Row> nested(Element e) {
            List<Element> values = kids(e, d, "value");
            List<Row> out = new ArrayList<>();
            for (int i = 0; i < values.size(); i++) {
                Map<String, String> c = new HashMap<>();
                c.put("id", attr(values.get(i), "id"));
                c.put("name", attr(values.get(i), "name"));
                out.add(FamilyXml.withRef(c, List.of(), i));
            }
            return out;
        }

        @Override
        void update(Element e, Row row) {
            for (String k : names) {
                putAttr(e, k, row.get(k));
            }
            List<Element> olds = kids(e, d, "value");
            ExtensionElements.replaceGroup(e, olds, FamilyXml.rewrite(olds, row.nested(),
                    () -> newVendor(e, d, "value"), (v, r) -> {
                        putAttr(v, "id", r.get("id"));
                        putAttr(v, "name", r.get("name"));
                    }));
        }
    }

    // ================================================================ async and failed jobs

    private PropertySection asyncSection() {
        List<PropertyField> f = new ArrayList<>(List.of(
                bool(SELF, "Asynchronous", "Continue in a job executed later.", "async", true, false,
                        "Set asynchronous"),
                bool(SELF, "Exclusive", "Exclusive jobs run one at a time per process instance.", "exclusive", true,
                        true, "Set exclusive"),
                failedJobRetryField()));
        if (d.flowable()) {
            f.add(bool(SELF, "Async leave", "Leave the activity asynchronously.", "asyncLeave", true, false,
                    "Set async leave"));
            f.add(bool(SELF, "Async leave exclusive", "Async leave jobs run exclusively.", "asyncLeaveExclusive",
                    true, false, "Set async leave exclusive"));
        }
        return sec("async", "Asynchronous continuation", f.toArray(PropertyField[]::new));
    }

    private TextField failedJobRetryField() {
        Supplier<String> get = () -> {
            Element el = live();
            List<Element> olds = el == null ? List.of() : extChildren(el, d, "failedJobRetryTimeCycle");
            return olds.isEmpty() ? "" : FamilyXml.text(olds.get(0)).trim();
        };
        return new TextField("Failed job retry", "Retry cycle such as R5/PT7M. Blank removes the element.", false,
                get, v -> {
                    String value = norm(v).trim();
                    if (value.equals(get.get())) {
                        return null;
                    }
                    return edit("Set failed job retry", e -> {
                        List<Element> olds = extChildren(e, d, "failedJobRetryTimeCycle");
                        List<Element> out = new ArrayList<>();
                        if (!value.isEmpty()) {
                            Element c = newVendor(e, d, "failedJobRetryTimeCycle");
                            setText(c, value);
                            out.add(c);
                        }
                        ExtensionElements.replaceVendorGroup(e, olds, out);
                    });
                }, new TextHints(0, false, TimerExpressions::checkRetryCycle));
    }

    // ================================================================ multi-instance, call activity, timer

    private PropertySection multiInstanceSection() {
        Function<Element, Element> loop = child("multiInstanceLoopCharacteristics");
        return sec("multiInstance", "Multi-instance",
                text(loop, "Collection", "Expression for the collection to iterate, for example ${items}.",
                        "collection", true, false, "Set collection").withHints(EXPRESSION_HINTS),
                text(loop, "Element variable", "Variable that receives each element.", "elementVariable", true,
                        false, "Set element variable"),
                text(loop, "Element index variable", "Variable that receives the loop index.",
                        "elementIndexVariable", true, false, "Set element index variable"));
    }

    private List<PropertySection> callActivitySections() {
        List<PropertyField> f = new ArrayList<>(List.of(
                bool(SELF, "Inherit variables", "Pass all variables to the called process.", "inheritVariables",
                        true, false, "Set inherit variables"),
                text(SELF, "Business key", "Business key of the called instance.", "businessKey", true, false,
                        "Set business key"),
                bool(SELF, "Inherit business key", "Reuse the parent business key.", "inheritBusinessKey", true,
                        false, "Set inherit business key")));
        if (d.flowable()) {
            f.add(choice(SELF, "Called element type", "Look up the called process by key or id.",
                    "calledElementType", true, List.of(new Choice("key", "Key"), new Choice("id", "Id")),
                    "Set called element type"));
            f.add(bool(SELF, "Same deployment", "Look up the called process in the same deployment.",
                    "sameDeployment", true, true, "Set same deployment"));
            f.add(bool(SELF, "Fallback to default tenant", "Fall back to the default tenant.",
                    "fallbackToDefaultTenant", true, false, "Set fallback to default tenant"));
            f.add(text(SELF, "Process instance name", "Name of the called instance.", "processInstanceName", true,
                    false, "Set process instance name"));
            f.add(text(SELF, "Id variable", "Variable that receives the instance id.", "idVariableName", true, false,
                    "Set id variable"));
            f.add(bool(SELF, "Complete asynchronously", "Complete the call asynchronously.", "completeAsync", true,
                    false, "Set complete asynchronously"));
        }
        return List.of(
                sec("callInstance", "Called instance", f.toArray(PropertyField[]::new)),
                sec("callIn", "Input mappings", mappingTable("in", "Variables passed into the called process.")),
                sec("callOut", "Output mappings", mappingTable("out",
                        "Variables copied back from the called process.")));
    }

    private TableField mappingTable(String local, String tip) {
        List<Column> cols = new ArrayList<>(List.of(
                Column.of("source", "Source", ColumnKind.TEXT, "Variable name in the source process."),
                Column.of("sourceExpression", "Source expression", ColumnKind.EXPRESSION,
                        "Expression that produces the value."),
                Column.of("target", "Target", ColumnKind.TEXT, "Variable name in the target process.")));
        List<String> names = new ArrayList<>(List.of("source", "sourceExpression", "target"));
        if (d.flowable()) {
            cols.add(new Column("targetExpression", "Target expression", null, ColumnKind.EXPRESSION, List.of(),
                    List.of(), false, false, null, Set.of()));
            cols.add(new Column("variables", "All variables", "Map all variables (variables=\"all\").",
                    ColumnKind.CHOICE, List.of(new Choice("", "No"), new Choice("all", "All")), List.of(), false,
                    false, null, Set.of()));
            names.addAll(List.of("targetExpression", "variables"));
        }
        List<String> allNames = List.copyOf(names);
        Codec codec = new Codec() {
            @Override
            List<Element> originals(Element owner) {
                return extChildren(owner, d, local);
            }

            @Override
            Element create(Element owner) {
                return newVendor(owner, d, local);
            }

            @Override
            Map<String, String> cells(Element e) {
                Map<String, String> c = new HashMap<>();
                for (String k : allNames) {
                    c.put(k, attr(e, k));
                }
                return c;
            }

            @Override
            void update(Element e, Row row) {
                for (String k : allNames) {
                    putAttr(e, k, row.get(k));
                }
            }
        };
        return table("in".equals(local) ? "Input mappings" : "Output mappings", tip, cols, null, codec,
                "in".equals(local) ? "Edit input mappings" : "Edit output mappings");
    }

    private PropertySection timerSection() {
        Function<Element, Element> timer = child("timerEventDefinition");
        Function<Element, Element> cycle = el -> {
            Element t = timer.apply(el);
            return t == null ? null : BpmnXml.findChild(t, "timeCycle");
        };
        List<PropertyField> f = new ArrayList<>();
        f.add(text(timer, "Business calendar", "Business calendar used for the timer.", "businessCalendarName", true,
                false, "Set business calendar"));
        if (cycle.apply(live()) != null) {
            f.add(text(cycle, "End date", "Stop a cycle timer at this date.", "endDate", true, false,
                    "Set timer end date").withHints(new TextHints(0, false,
                            v -> TimerExpressions.checkOptionalDate(v, Clock.systemDefaultZone()))));
        }
        return sec("timer", "Timer extensions", f.toArray(PropertyField[]::new));
    }

    // ================================================================ generic builders

    private static Function<Element, Element> child(String localName) {
        return el -> BpmnXml.findChild(el, localName);
    }

    private PropertySection sec(String suffix, String title, PropertyField... fields) {
        return new PropertySection(d.preferredPrefix() + "." + suffix, title, List.of(fields));
    }

    private PropertySection sec(String suffix, String title, TableField table) {
        return sec(suffix, title, (PropertyField) table);
    }

    /**
     * Text attribute. When {@code cmd} is null, the caller supplies its own setter through the last argument
     * variant {@link #text(Function, String, String, String, boolean, boolean, String, Function)}.
     */
    private TextField text(Function<Element, Element> scope, String label, String tip, String local, boolean q,
                           boolean multiline, String cmd) {
        return text(scope, label, tip, local, q, multiline, cmd, null);
    }

    private TextField text(Function<Element, Element> scope, String label, String tip, String local, boolean q,
                           boolean multiline, String cmd, Function<String, ICommand> custom) {
        Supplier<String> get = () -> {
            Element t = scopeOf(scope);
            return t == null ? "" : norm(read(t, local, q));
        };
        Function<String, ICommand> set = custom != null ? custom : v -> {
            String nv = norm(v);
            if (nv.equals(get.get())) {
                return null;
            }
            return edit(cmd, root -> {
                Element t = scope.apply(root);
                if (t != null) {
                    write(t, local, q, nv);
                }
            });
        };
        return new TextField(label, tip, multiline, get, set);
    }

    private BooleanField bool(Function<Element, Element> scope, String label, String tip, String local, boolean q,
                              boolean dflt, String cmd) {
        Supplier<Boolean> get = () -> {
            Element t = scopeOf(scope);
            String v = t == null ? "" : norm(read(t, local, q));
            return "true".equals(v) ? Boolean.TRUE : "false".equals(v) ? Boolean.FALSE : dflt;
        };
        return new BooleanField(label, tip, get, v -> {
            if (v == null || v.equals(get.get())) {
                return null;
            }
            return edit(cmd, root -> {
                Element t = scope.apply(root);
                if (t != null) {
                    write(t, local, q, v == dflt ? "" : v.toString());
                }
            });
        });
    }

    private ChoiceField choice(Function<Element, Element> scope, String label, String tip, String local, boolean q,
                               List<Choice> choices, String cmd) {
        Supplier<String> get = () -> {
            Element t = scopeOf(scope);
            return t == null ? "" : norm(read(t, local, q));
        };
        return new ChoiceField(label, tip, choices, get, v -> {
            String nv = norm(v);
            if (nv.equals(get.get())) {
                return null;
            }
            return edit(cmd, root -> {
                Element t = scope.apply(root);
                if (t != null) {
                    write(t, local, q, nv);
                }
            });
        });
    }

    private String read(Element t, String local, boolean q) {
        return q ? qAttr(t, d, local) : attr(t, local);
    }

    private void write(Element t, String local, boolean q, String v) {
        if (q) {
            putQAttr(t, d, local, v);
        } else {
            putAttr(t, local, v);
        }
    }

    private Element scopeOf(Function<Element, Element> scope) {
        Element el = live();
        return el == null ? null : scope.apply(el);
    }

    private TableField table(String label, String tip, List<Column> cols, NestedTable nested, Codec c, String cmd) {
        Supplier<List<Row>> rows = () -> {
            Element o = live();
            return o == null ? List.of() : rowsOf(c, o);
        };
        Function<List<Row>, ICommand> set = newRows -> {
            if (live() == null || key(newRows).equals(key(rows.get()))) {
                return null;
            }
            return edit(cmd, root -> {
                List<Element> olds = c.originals(root);
                List<Element> out = FamilyXml.rewrite(olds, newRows, () -> c.create(root), c::update);
                c.place(root, olds, out);
            });
        };
        return new TableField(label, tip, cols, nested, rows, set);
    }

    private static List<Row> rowsOf(Codec c, Element owner) {
        List<Element> originals = c.originals(owner);
        List<Row> out = new ArrayList<>();
        for (int i = 0; i < originals.size(); i++) {
            out.add(FamilyXml.withRef(c.cells(originals.get(i)), c.nested(originals.get(i)), i));
        }
        return out;
    }

    /** Undoable edit of this element. The mutation receives the live element. */
    ICommand edit(String label, Consumer<Element> mutation) {
        return new ElementEditCommand(doc, label, id, mutation);
    }

    private Element live() {
        return doc.findElementById(id);
    }

    /** Row source and element mutation for one table. */
    abstract class Codec {
        abstract List<Element> originals(Element owner);

        abstract Element create(Element owner);

        abstract Map<String, String> cells(Element e);

        List<Row> nested(Element e) {
            return List.of();
        }

        abstract void update(Element e, Row row);

        void place(Element owner, List<Element> olds, List<Element> out) {
            ExtensionElements.replaceVendorGroup(owner, olds, out);
        }
    }

    private static <T> Set<T> union(Set<T> a, Set<T> b, Set<T> c) {
        HashSet<T> s = new HashSet<>(a);
        s.addAll(b);
        s.addAll(c);
        return Set.copyOf(s);
    }
}
