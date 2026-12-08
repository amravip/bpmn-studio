package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.ChoiceField;
import com.bpmnstudio.core.properties.PropertyField.ClassField;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;

/**
 * Activiti and Flowable property sections, field and listener tables, validators and the namespace
 * conversion quick fix. Every write is checked against the serialized XML, and undo/redo is verified
 * byte-for-byte at the serialization level.
 */
public class ActivitiFamilyWiringTest {

    private static final String ACT_NS = "http://activiti.org/bpmn";
    private static final String FLW_NS = "http://flowable.org/bpmn";

    private static final String ACT_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               xmlns:act="http://activiti.org/bpmn"
                               xmlns:vnd="urn:example:vendor"
                               id="Definitions_1" targetNamespace="http://example.org/bpmn">
              <bpmn2:process id="Process_1" name="Main" isExecutable="true">
                <bpmn2:startEvent id="Start_1" name="Start">
                  <bpmn2:outgoing>Flow_1</bpmn2:outgoing>
                </bpmn2:startEvent>
                <bpmn2:serviceTask id="Service_1" name="Call" act:class="com.acme.OldDelegate">
                  <bpmn2:documentation>Calls the service</bpmn2:documentation>
                  <bpmn2:incoming>Flow_1</bpmn2:incoming>
                </bpmn2:serviceTask>
                <bpmn2:serviceTask id="Fields_1" name="Fields" act:class="com.acme.Fields">
                  <bpmn2:extensionElements>
                    <act:field name="a" stringValue="one"/>
                    <act:field name="b" expression="${two}"/>
                    <act:field name="c"><act:string><![CDATA[multi
            line]]></act:string></act:field>
                    <act:field name="d"><act:expression>${four}</act:expression></act:field>
                    <vnd:marker>keep-me</vnd:marker>
                  </bpmn2:extensionElements>
                </bpmn2:serviceTask>
                <bpmn2:serviceTask id="Expr_1" name="Expr" act:expression="#{orders.approve(execution)}"/>
                <bpmn2:userTask id="User_1" name="Review" act:assignee="kermit"/>
                <bpmn2:callActivity id="Call_1" name="Sub" calledElement="Sub_1"/>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Service_1">
                  <bpmn2:extensionElements>
                    <act:executionListener event="take" class="com.acme.Take" vnd:keep="1">
                      <vnd:note>keep-child</vnd:note>
                    </act:executionListener>
                  </bpmn2:extensionElements>
                </bpmn2:sequenceFlow>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static final String FLW_BARE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               id="Definitions_1" targetNamespace="http://example.org/bpmn">
              <bpmn2:process id="Process_1" isExecutable="true">
                <bpmn2:serviceTask id="Service_1" name="Call"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    // ================================================================ helpers

    private static List<PropertySection> sections(ActivitiTargetRuntime rt, BpmnDocument doc, String id) {
        return rt.getPropertySections(doc, id);
    }

    private static PropertySection section(List<PropertySection> list, String id) {
        for (PropertySection s : list) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        throw new AssertionError("no section " + id + " in " + list.stream().map(PropertySection::id).toList());
    }

    private static PropertyField field(List<PropertySection> list, String sectionId, String label) {
        for (PropertyField f : section(list, sectionId).fields()) {
            if (f.label().equals(label)) {
                return f;
            }
        }
        throw new AssertionError("no field " + label + " in " + sectionId);
    }

    private static String exec(BpmnDocument doc, CommandStack stack, ICommand cmd) throws IOException {
        assertNotNull(cmd, "setter returned no command");
        stack.execute(cmd);
        return canon(doc);
    }

    /** Canonical serialization of the live DOM (sorted attributes), comparable before and after undo. */
    private static String canon(BpmnDocument doc) throws IOException {
        String xml = new String(BpmnDocument.serializeDom(doc.getDom(), java.nio.charset.StandardCharsets.UTF_8),
                java.nio.charset.StandardCharsets.UTF_8);
        return xml.replace("\r\n", "\n");
    }

    private static int count(String s, String t) {
        int n = 0;
        for (int i = s.indexOf(t); i >= 0; i = s.indexOf(t, i + t.length())) {
            n++;
        }
        return n;
    }

    private static Row cell(Row r, String key, String value) {
        Map<String, String> c = new HashMap<>(r.cells());
        c.put(key, value);
        return new Row(c, r.nested());
    }

    private static List<IBpmnValidator> validators(ActivitiTargetRuntime rt) {
        return rt.getValidators();
    }

    private static List<ValidationIssue> run(List<IBpmnValidator> vs, BpmnDocument doc) {
        List<ValidationIssue> out = new ArrayList<>();
        for (IBpmnValidator v : vs) {
            out.addAll(v.validate(doc));
        }
        return out;
    }

    private static boolean hasRule(List<ValidationIssue> issues, String ruleId, ValidationSeverity severity) {
        return issues.stream().anyMatch(i -> i.ruleId().equals(ruleId) && i.severity() == severity);
    }

    private static TableField table(List<PropertySection> list, String sectionId) {
        return (TableField) section(list, sectionId).fields().get(0);
    }

    // ================================================================ sections per element type

    @Test
    void sectionsAppearOnTheRightElementTypes() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        List<String> service = sections(rt, doc, "Service_1").stream().map(PropertySection::id).toList();
        assertTrue(service.containsAll(List.of("activiti.implementation", "activiti.fields", "activiti.errorMapping",
                "activiti.listeners", "activiti.async")), service.toString());
        List<String> user = sections(rt, doc, "User_1").stream().map(PropertySection::id).toList();
        assertTrue(user.containsAll(List.of("activiti.userTask", "activiti.formProperties", "activiti.taskListeners")), user.toString());
        assertFalse(user.contains("activiti.implementation"), user.toString());
        List<String> flow = sections(rt, doc, "Flow_1").stream().map(PropertySection::id).toList();
        assertEquals(List.of("activiti.listeners"), flow);
        assertTrue(sections(rt, doc, "Call_1").stream().map(PropertySection::id).toList()
                .containsAll(List.of("activiti.callInstance", "activiti.callIn", "activiti.callOut")));
        assertTrue(sections(rt, doc, "Start_1").stream().map(PropertySection::id).toList()
                .contains("activiti.startEvent"));
        assertTrue(sections(rt, doc, "Process_1").stream().map(PropertySection::id).toList()
                .containsAll(List.of("activiti.process", "activiti.eventListeners")));
        assertTrue(sections(rt, doc, "Missing_1").isEmpty());
    }

    @Test
    void flowableOnlyItemsAppearOnlyForFlowable() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        List<PropertySection> act = sections(new ActivitiTargetRuntime(), doc, "Service_1");
        assertTrue(act.stream().flatMap(s -> s.fields().stream()).noneMatch(f -> "Triggerable".equals(f.label())));
        List<PropertySection> flw = new FlowableTargetRuntime().getPropertySections(doc, "Service_1");
        assertTrue(flw.stream().flatMap(s -> s.fields().stream()).anyMatch(f -> "Triggerable".equals(f.label())));
        assertTrue(flw.stream().anyMatch(s -> s.id().equals("flowable.implementation")));
    }

    @Test
    void flowableErrorVariablesAreWrittenOnTheErrorEventDefinition() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString("""
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   id="Definitions_1" targetNamespace="http://example.org/bpmn">
                  <bpmn2:process id="Process_1" isExecutable="true">
                    <bpmn2:serviceTask id="Service_1" name="Call"/>
                    <bpmn2:boundaryEvent id="Catch_1" attachedToRef="Service_1">
                      <bpmn2:errorEventDefinition id="ErrDef_1"/>
                    </bpmn2:boundaryEvent>
                  </bpmn2:process>
                </bpmn2:definitions>
                """);
        CommandStack stack = new CommandStack();
        assertTrue(sections(new ActivitiTargetRuntime(), doc, "Catch_1").stream()
                .noneMatch(s -> s.id().endsWith(".errorVariables")), "Flowable only");
        TextField name = (TextField) field(new FlowableTargetRuntime().getPropertySections(doc, "Catch_1"),
                "flowable.errorVariables", "Error variable name");
        String after = exec(doc, stack, name.setter().apply("caughtError"));
        assertTrue(after.matches("(?s).*<bpmn2:errorEventDefinition[^>]*flowable:errorVariableName=\"caughtError\".*"),
                after);
        assertFalse(after.matches("(?s).*<bpmn2:boundaryEvent[^>]*errorVariableName.*"), after);
    }

    @Test
    void expressionTasksOfferNoFieldInjectionOrErrorMapping() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        List<String> ids = sections(new ActivitiTargetRuntime(), doc, "Expr_1").stream().map(PropertySection::id)
                .toList();
        assertTrue(ids.contains("activiti.implementation"), ids.toString());
        assertFalse(ids.contains("activiti.fields"), ids.toString());
        assertFalse(ids.contains("activiti.errorMapping"), ids.toString());
        List<String> classIds = sections(new ActivitiTargetRuntime(), doc, "Service_1").stream()
                .map(PropertySection::id).toList();
        assertTrue(classIds.contains("activiti.fields") && classIds.contains("activiti.errorMapping"),
                classIds.toString());
        List<String> order = classIds.stream().filter(i -> i.endsWith(".implementation") || i.endsWith(".listeners"))
                .toList();
        assertEquals(List.of("activiti.implementation", "activiti.listeners"), order,
                "the element's own settings come before listeners");
    }

    @Test
    void classReferencesListDelegatesAndListenersButNotExpressions() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        List<com.bpmnstudio.runtime.api.ClassReference> refs = new ActivitiTargetRuntime().getClassReferences(doc);
        List<String> seen = refs.stream().map(r -> r.elementId() + "=" + r.className() + ":" + r.supertypes())
                .toList();
        assertTrue(seen.contains("Service_1=com.acme.OldDelegate:[org.activiti.engine.delegate.JavaDelegate]"),
                seen.toString());
        assertTrue(seen.contains("Flow_1=com.acme.Take:[org.activiti.engine.delegate.ExecutionListener]"),
                seen.toString());
        assertTrue(refs.stream().noneMatch(r -> r.elementId().equals("Expr_1")), "expressions are not classes");
        assertTrue(new FlowableTargetRuntime().getClassReferences(doc).isEmpty(),
                "activiti: attributes are not Flowable references");
    }

    // ================================================================ implementation and expressions

    @Test
    void setClassWritesDeclaredPrefixAndUndoRedoRestoreXml() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        String before = canon(doc);
        ClassField cls = (ClassField) field(sections(rt, doc, "Service_1"), "activiti.implementation", "Java class");
        assertEquals("com.acme.OldDelegate", cls.value().get());

        String after = exec(doc, stack, cls.setter().apply("com.acme.NewDelegate"));
        assertTrue(after.contains("act:class=\"com.acme.NewDelegate\""), after);
        assertFalse(after.contains("xmlns:activiti"), "the declared prefix must be reused");

        stack.undo();
        assertEquals(before, canon(doc), "undo restores the serialized XML");
        stack.redo();
        assertEquals(after, canon(doc), "redo reproduces the edited XML");
    }

    @Test
    void unchangedSetterReturnsNull() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        ClassField cls = (ClassField) field(sections(rt, doc, "Service_1"), "activiti.implementation", "Java class");
        assertNull(cls.setter().apply("com.acme.OldDelegate"));
        TableField fields = table(sections(rt, doc, "Fields_1"), "activiti.fields");
        assertNull(fields.setter().apply(fields.rows().get()));
    }

    @Test
    void switchingClassToExpressionClearsClassInOneUndoStep() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        String before = canon(doc);
        ChoiceField type = (ChoiceField) field(sections(rt, doc, "Service_1"), "activiti.implementation",
                "Implementation type");
        assertEquals("class", type.value().get());
        String after = exec(doc, stack, type.setter().apply("expression"));
        assertFalse(after.contains("act:class=\"com.acme.OldDelegate\""), after);
        assertTrue(stack.canUndo());
        stack.undo();
        assertEquals(before, canon(doc));
    }

    @Test
    void expressionSetterWritesExpressionAttribute() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        ChoiceField type = (ChoiceField) field(sections(rt, doc, "Expr_1"), "activiti.implementation", "Implementation type");
        assertEquals("expression", type.value().get());
        TextField expr = (TextField) field(sections(rt, doc, "Expr_1"), "activiti.implementation", "Expression");
        assertEquals("#{orders.approve(execution)}", expr.value().get());
        String after = exec(doc, stack, expr.setter().apply("${calculator.total}"));
        assertTrue(after.contains("act:expression=\"${calculator.total}\""), after);
        assertTrue(expr.tooltip().contains("#{") && expr.tooltip().contains("${") && expr.tooltip().contains("execution"));
    }

    @Test
    void delegateExpressionTypeIsDetectedFromXml() throws IOException {
        String xml = ACT_FIXTURE.replace("act:expression=\"#{orders.approve(execution)}\"",
                "act:delegateExpression=\"${myDelegateBean}\"");
        BpmnDocument doc = BpmnDocument.fromString(xml);
        ChoiceField type = (ChoiceField) field(sections(new ActivitiTargetRuntime(), doc, "Expr_1"),
                "activiti.implementation", "Implementation type");
        assertEquals("delegateExpression", type.value().get());
    }

    // ================================================================ field injection

    @Test
    void fieldInjectionReadsAllFourForms() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        TableField fields = table(sections(new ActivitiTargetRuntime(), doc, "Fields_1"), "activiti.fields");
        List<Row> rows = fields.rows().get();
        assertEquals(4, rows.size());
        assertEquals("one", rows.get(0).get("value"));
        assertEquals("string", rows.get(0).get("kind"));
        assertEquals("expression", rows.get(1).get("kind"));
        assertEquals("${two}", rows.get(1).get("value"));
        assertEquals("multi\nline", rows.get(2).get("value"));
        assertEquals("${four}", rows.get(3).get("value"));
    }

    @Test
    void fieldInjectionWritesMultilineAsChildAndKeepsUnknownNodes() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TableField fields = table(sections(rt, doc, "Fields_1"), "activiti.fields");
        List<Row> rows = new ArrayList<>(fields.rows().get());
        rows.set(0, cell(rows.get(0), "value", "uno"));
        rows.add(new Row(Map.of("name", "e", "kind", "string", "value", "two\nlines")));
        String after = exec(doc, stack, fields.setter().apply(rows));
        assertTrue(after.contains("act:field name=\"a\" stringValue=\"uno\""), after);
        assertTrue(after.contains("<act:string><![CDATA[two\nlines]]></act:string>"), after);
        assertTrue(after.contains("<vnd:marker>keep-me</vnd:marker>"), after);
        assertTrue(after.contains("<act:string><![CDATA[multi\nline]]></act:string>"), "unchanged form kept");
        List<Row> reread = table(sections(rt, doc, "Fields_1"), "activiti.fields").rows().get();
        assertEquals(5, reread.size());
    }

    @Test
    void errorMappingWritesMapException() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TableField map = table(sections(rt, doc, "Service_1"), "activiti.errorMapping");
        String after = exec(doc, stack, map.setter().apply(List.of(new Row(
                Map.of("errorCode", "E1", "includeChildExceptions", "true", "class", "com.acme.BadInput")))));
        assertTrue(after.contains("<act:mapException errorCode=\"E1\" includeChildExceptions=\"true\">com.acme.BadInput</act:mapException>"),
                after);
    }

    // ================================================================ listeners

    @Test
    void listenerRowsReuseOriginalsAndKeepUnknownAttributesAndChildren() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        String original = canon(doc);
        TableField ls = table(sections(rt, doc, "Flow_1"), "activiti.listeners");
        List<Row> rows = ls.rows().get();
        assertEquals("take", rows.get(0).get("event"));
        assertEquals("class", rows.get(0).get("type"));
        // add a second listener, then edit the class of the first one
        List<Row> edited = new ArrayList<>();
        edited.add(cell(rows.get(0), "class", "com.acme.Taken"));
        edited.add(new Row(Map.of("event", "take", "type", "expression", "expression", "${audit.log()}")));
        String after = exec(doc, stack, ls.setter().apply(edited));
        assertTrue(after.contains("class=\"com.acme.Taken\""), after);
        assertTrue(after.contains("<vnd:note>keep-child</vnd:note>"), "unknown child kept on reused listener");
        assertTrue(after.contains("vnd:keep=\"1\""), "unknown attribute kept on reused listener");
        assertTrue(after.contains("expression=\"${audit.log()}\""), after);
        // reorder: the expression listener moves in front of the class listener
        List<Row> current = ls.rows().get();
        List<Row> reordered = List.of(current.get(1), current.get(0));
        String reorderedXml = exec(doc, stack, ls.setter().apply(reordered));
        assertTrue(reorderedXml.indexOf("expression=\"${audit.log()}\"") < reorderedXml.indexOf("class=\"com.acme.Taken\""),
                reorderedXml);
        stack.undo();
        assertEquals(after, canon(doc));
        stack.undo();
        assertEquals(original, canon(doc));
        stack.redo();
        assertEquals(after, canon(doc));
    }

    @Test
    void listenerNestedFieldsAreAddedAndRemoved() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TableField ls = table(sections(rt, doc, "Flow_1"), "activiti.listeners");
        Row r = ls.rows().get().get(0);
        Row withField = new Row(Map.of("_ref", r.get("_ref"), "event", "take", "type", "class",
                "class", "com.acme.Take"), List.of(new Row(Map.of("name", "mode", "kind", "string", "value", "fast"))));
        String after = exec(doc, stack, ls.setter().apply(List.of(withField)));
        assertTrue(after.contains("<act:field name=\"mode\" stringValue=\"fast\"/>"), after);
        assertTrue(after.contains("<vnd:note>keep-child</vnd:note>"));
        String removed = exec(doc, stack, ls.setter().apply(List.of()));
        assertFalse(removed.contains("executionListener"), removed);
        assertFalse(removed.contains("<bpmn2:extensionElements>\n                  </bpmn2:extensionElements>"));
    }

    // ================================================================ user task, forms, call activity, async

    @Test
    void formPropertiesWithEnumValuesAreWritten() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TableField forms = table(sections(rt, doc, "User_1"), "activiti.formProperties");
        Row nestedValue = new Row(Map.of("id", "yes", "name", "Yes"));
        Row prop = new Row(Map.of("id", "approved", "name", "Approved", "type", "enum", "required", "true"),
                List.of(nestedValue));
        String after = exec(doc, stack, forms.setter().apply(List.of(prop)));
        assertTrue(after.contains("<act:formProperty id=\"approved\" name=\"Approved\" required=\"true\" type=\"enum\">"),
                after);
        assertTrue(after.contains("<act:value id=\"yes\" name=\"Yes\"/>"), after);
    }

    @Test
    void callActivityInAndOutMappingsAreWritten() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TableField in = table(sections(rt, doc, "Call_1"), "activiti.callIn");
        String afterIn = exec(doc, stack, in.setter().apply(List.of(
                new Row(Map.of("source", "orderId", "target", "id")))));
        assertTrue(afterIn.contains("<act:in source=\"orderId\" target=\"id\"/>"), afterIn);
        TableField out = table(sections(rt, doc, "Call_1"), "activiti.callOut");
        String afterOut = exec(doc, stack, out.setter().apply(List.of(
                new Row(Map.of("source", "result", "target", "approved")))));
        assertTrue(afterOut.contains("<act:out source=\"result\" target=\"approved\"/>"), afterOut);
    }

    @Test
    void failedJobRetryCycleWritesExtensionElementAndRemovesEmptyContainer() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TextField retry = (TextField) field(sections(rt, doc, "Service_1"), "activiti.async", "Failed job retry");
        String after = exec(doc, stack, retry.setter().apply("R5/PT7M"));
        assertTrue(after.contains("<act:failedJobRetryTimeCycle>R5/PT7M</act:failedJobRetryTimeCycle>"), after);
        // documentation stays first, extensionElements comes right after it
        assertTrue(after.indexOf("<bpmn2:documentation>") < after.indexOf("<bpmn2:extensionElements>"), after);
        String cleared = exec(doc, stack, retry.setter().apply(""));
        assertFalse(cleared.contains("failedJobRetryTimeCycle"), cleared);
        assertEquals(count(ACT_FIXTURE, "<bpmn2:extensionElements>"), count(cleared, "<bpmn2:extensionElements>"), cleared);
    }

    @Test
    void fieldRemovalKeepsOtherExtensionChildrenAndUndoRestoresXml() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        String before = canon(doc);
        TableField fields = table(sections(rt, doc, "Fields_1"), "activiti.fields");
        String cleared = exec(doc, stack, fields.setter().apply(List.of(
                new Row(Map.of("name", "stays", "kind", "string", "value", "x")))));
        assertFalse(cleared.contains("act:field name=\"b\""), cleared);
        assertTrue(cleared.contains("<vnd:marker>keep-me</vnd:marker>"), cleared);
        stack.undo();
        assertEquals(before, canon(doc));
    }

    @Test
    void userTaskAssigneeIsEditedWithDeclaredPrefix() throws IOException {
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(ACT_FIXTURE);
        CommandStack stack = new CommandStack();
        TextField assignee = (TextField) field(sections(rt, doc, "User_1"), "activiti.userTask", "Assignee");
        assertEquals("kermit", assignee.value().get());
        String after = exec(doc, stack, assignee.setter().apply("gonzo"));
        assertTrue(after.contains("act:assignee=\"gonzo\""), after);
    }

    // ================================================================ namespace declarations

    @Test
    void undoRemovesAddedNamespaceDeclarationAndRedoRestoresIt() throws IOException {
        FlowableTargetRuntime rt = new FlowableTargetRuntime();
        BpmnDocument doc = BpmnDocument.fromString(FLW_BARE);
        CommandStack stack = new CommandStack();
        String before = canon(doc);
        ClassField cls = (ClassField) field(rt.getPropertySections(doc, "Service_1"), "flowable.implementation",
                "Java class");
        String after = exec(doc, stack, cls.setter().apply("com.acme.Flw"));
        assertTrue(after.contains("xmlns:flowable=\"" + FLW_NS + "\""), after);
        assertTrue(after.contains("flowable:class=\"com.acme.Flw\""), after);
        stack.undo();
        assertEquals(before, canon(doc));
        assertFalse(canon(doc).contains("xmlns:flowable"));
        stack.redo();
        assertEquals(after, canon(doc));
    }


    // ================================================================ validators

    @Test
    void serviceTaskWithoutImplementationWarns() throws IOException {
        BpmnDocument doc = BpmnDocument.fromString(FLW_BARE);
        List<ValidationIssue> issues = run(validators(new ActivitiTargetRuntime()), doc);
        assertTrue(hasRule(issues, "activiti.serviceTask.missingImplementation", ValidationSeverity.WARNING), issues.toString());
        List<ValidationIssue> flw = run(new FlowableTargetRuntime().getValidators(), doc);
        assertTrue(hasRule(flw, "flowable.serviceTask.missingImplementation", ValidationSeverity.WARNING));
    }

    @Test
    void multipleImplementationsIsAnError() throws IOException {
        String xml = ACT_FIXTURE.replace("act:class=\"com.acme.OldDelegate\"",
                "act:class=\"com.acme.OldDelegate\" act:expression=\"${x}\"");
        List<ValidationIssue> issues = run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(xml));
        assertTrue(hasRule(issues, "activiti.implementation.multiple", ValidationSeverity.ERROR), issues.toString());
    }

    @Test
    void malformedExpressionWarnsAndUnbalancedIsAnError() throws IOException {
        String malformed = ACT_FIXTURE.replace("act:expression=\"#{orders.approve(execution)}\"",
                "act:expression=\"orders.approve(execution)\"");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(malformed)),
                "activiti.expression.malformed", ValidationSeverity.WARNING));
        String unbalanced = ACT_FIXTURE.replace("act:expression=\"#{orders.approve(execution)}\"",
                "act:expression=\"#{orders.approve(execution)\"");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(unbalanced)),
                "activiti.expression.unbalanced", ValidationSeverity.ERROR));
        String empty = ACT_FIXTURE.replace("act:expression=\"#{orders.approve(execution)}\"", "act:expression=\"\"");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(empty)),
                "activiti.expression.empty", ValidationSeverity.ERROR));
        assertFalse(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(ACT_FIXTURE)),
                "activiti.expression.malformed", ValidationSeverity.WARNING));
    }

    @Test
    void invalidClassNameWarns() throws IOException {
        String xml = ACT_FIXTURE.replace("com.acme.OldDelegate", "9not a class");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(xml)),
                "activiti.className.invalid", ValidationSeverity.WARNING));
    }

    @Test
    void listenerRulesCheckImplementationAndEvent() throws IOException {
        // Activiti 5 files often put event="start" on sequence-flow listeners: Activiti 5 runs them on take anyway,
        // Activiti 6+ never does. A warning on the owning flow, not an error without an element.
        String startOnFlow = ACT_FIXTURE.replace("event=\"take\" class=\"com.acme.Take\"", "event=\"start\" class=\"com.acme.Take\"");
        List<ValidationIssue> flowIssues = run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(startOnFlow));
        assertTrue(flowIssues.stream().anyMatch(i -> i.ruleId().equals("activiti.listener.sequenceFlowEvent")
                && i.severity() == ValidationSeverity.WARNING && "Flow_1".equals(i.elementId())), flowIssues.toString());
        assertFalse(hasRule(flowIssues, "activiti.listener.invalidEvent", ValidationSeverity.ERROR));
        String badEvent = ACT_FIXTURE.replace("<bpmn2:callActivity id=\"Call_1\" name=\"Sub\" calledElement=\"Sub_1\"/>",
                "<bpmn2:callActivity id=\"Call_1\" name=\"Sub\" calledElement=\"Sub_1\"><bpmn2:extensionElements>"
                        + "<act:executionListener event=\"take\" class=\"com.acme.Take\"/></bpmn2:extensionElements>"
                        + "</bpmn2:callActivity>");
        List<ValidationIssue> taskIssues = run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(badEvent));
        assertTrue(taskIssues.stream().anyMatch(i -> i.ruleId().equals("activiti.listener.invalidEvent")
                && i.severity() == ValidationSeverity.ERROR && "Call_1".equals(i.elementId())), taskIssues.toString());
        String noImpl = ACT_FIXTURE.replace("event=\"take\" class=\"com.acme.Take\"", "event=\"take\"");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(noImpl)),
                "activiti.listener.missingImplementation", ValidationSeverity.ERROR));
        assertFalse(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(ACT_FIXTURE)),
                "activiti.listener.invalidEvent", ValidationSeverity.ERROR));
    }

    @Test
    void formPropertyAndMappingRules() throws IOException {
        String xml = ACT_FIXTURE.replace("<bpmn2:userTask id=\"User_1\" name=\"Review\" act:assignee=\"kermit\"/>",
                "<bpmn2:userTask id=\"User_1\" name=\"Review\"><bpmn2:extensionElements>"
                        + "<act:formProperty name=\"noId\" type=\"enum\"/></bpmn2:extensionElements></bpmn2:userTask>"
                        + "<bpmn2:callActivity id=\"Call_2\" calledElement=\"Sub\"><bpmn2:extensionElements>"
                        + "<act:in source=\"a\" sourceExpression=\"${b}\"/></bpmn2:extensionElements></bpmn2:callActivity>");
        List<ValidationIssue> issues = run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(xml));
        assertTrue(hasRule(issues, "activiti.formProperty.missingId", ValidationSeverity.ERROR), issues.toString());
        assertTrue(hasRule(issues, "activiti.formProperty.enumWithoutValues", ValidationSeverity.ERROR), issues.toString());
        assertTrue(hasRule(issues, "activiti.callActivity.mapping.missingTarget", ValidationSeverity.ERROR), issues.toString());
        assertTrue(hasRule(issues, "activiti.callActivity.mapping.ambiguousSource", ValidationSeverity.ERROR), issues.toString());
    }

    @Test
    void multiInstanceWithoutCollectionWarns() throws IOException {
        String xml = ACT_FIXTURE.replace("<bpmn2:userTask id=\"User_1\" name=\"Review\" act:assignee=\"kermit\"/>",
                "<bpmn2:userTask id=\"User_1\" name=\"Review\" act:assignee=\"kermit\"><bpmn2:multiInstanceLoopCharacteristics act:elementVariable=\"item\"/></bpmn2:userTask>");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(xml)),
                "activiti.multiInstance.elementVariableWithoutCollection", ValidationSeverity.WARNING));
    }

    @Test
    void flowableOnlyAttributeWarnsOnActiviti() throws IOException {
        String xml = ACT_FIXTURE.replace("act:assignee=\"kermit\"", "act:assignee=\"kermit\" act:triggerable=\"true\"");
        assertTrue(hasRule(run(validators(new ActivitiTargetRuntime()), BpmnDocument.fromString(xml)),
                "activiti.flowableOnly", ValidationSeverity.WARNING));
    }

    @Test
    void foreignNamespaceWarnsAndConversionQuickFixIsUndoable() throws IOException {
        String xml = ACT_FIXTURE.replace("xmlns:act=\"http://activiti.org/bpmn\"",
                "xmlns:act=\"http://activiti.org/bpmn\" xmlns:flowable=\"" + FLW_NS + "\"");
        BpmnDocument doc = BpmnDocument.fromString(xml);
        FlowableTargetRuntime rt = new FlowableTargetRuntime();
        List<ValidationIssue> issues = run(rt.getValidators(), doc);
        ValidationIssue foreign = issues.stream().filter(i -> i.ruleId().equals("flowable.foreignNamespace"))
                .findFirst().orElseThrow(() -> new AssertionError(issues.toString()));
        IQuickFix fix = rt.getQuickFixes(foreign).get(0);
        assertTrue(fix.getLabel().contains("Convert activiti: extensions to flowable:"), fix.getLabel());

        CommandStack stack = new CommandStack();
        String before = canon(doc);
        String after = exec(doc, stack, fix.createCommand(doc, foreign));
        assertFalse(after.contains("activiti.org"), after);
        assertFalse(after.contains("act:"), after);
        assertTrue(after.contains("flowable:assignee=\"kermit\""), after);
        assertTrue(after.contains("<vnd:marker>keep-me</vnd:marker>"), after);
        stack.undo();
        assertEquals(before, canon(doc));
        stack.redo();
        assertEquals(after, canon(doc));
    }

    @Test
    void compactMultiInstanceEndTagWarnsOnActivitiAndTheFixAddsALineBreak() throws IOException {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                    xmlns:activiti="http://activiti.org/bpmn" id="D" targetNamespace="t">
                  <bpmn2:process id="P" isExecutable="true">
                    <bpmn2:userTask id="Multi_1" activiti:assignee="x"><bpmn2:multiInstanceLoopCharacteristics isSequential="false"/></bpmn2:userTask>
                    <bpmn2:userTask id="Ok_1"><bpmn2:multiInstanceLoopCharacteristics isSequential="true"/>
                    </bpmn2:userTask>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(xml);
        ActivitiTargetRuntime rt = new ActivitiTargetRuntime();
        List<ValidationIssue> issues = run(rt.getValidators(), doc);
        List<ValidationIssue> compact = issues.stream()
                .filter(i -> i.ruleId().equals("activiti.multiInstance.compactEndTag")).toList();
        assertEquals(1, compact.size(), issues.toString());
        assertEquals("Multi_1", compact.get(0).elementId());
        assertTrue(run(new FlowableTargetRuntime().getValidators(), doc).stream()
                .noneMatch(i -> i.ruleId().endsWith("compactEndTag")), "Flowable parses compact XML fully");

        CommandStack stack = new CommandStack();
        String before = canon(doc);
        exec(doc, stack, rt.getQuickFixes(compact.get(0)).get(0).createCommand(doc, compact.get(0)));
        assertTrue(run(rt.getValidators(), doc).stream().noneMatch(i -> i.ruleId().endsWith("compactEndTag")));
        assertTrue(new String(doc.toBytes(), java.nio.charset.StandardCharsets.UTF_8)
                .contains("isSequential=\"false\"/>\n    </bpmn2:userTask>"));
        stack.undo();
        assertEquals(before, canon(doc));
    }

    @Test
    void newDiagramsForAnEngineDeclareItsNamespaceAndAreDetectedAsThatEngine() throws Exception {
        com.bpmnstudio.core.validation.BpmnSchemaValidator schema = new com.bpmnstudio.core.validation.BpmnSchemaValidator();
        for (var rt : List.of(new ActivitiTargetRuntime(), new FlowableTargetRuntime())) {
            for (var type : com.bpmnstudio.core.template.BpmnTemplates.TemplateType.values()) {
                String xml = com.bpmnstudio.core.template.BpmnTemplates.create(type, "orders", "Orders", true,
                        rt.getNewDiagramTargetNamespace(), rt.getVendorNamespaces());
                BpmnDocument doc = BpmnDocument.fromString(xml);
                for (var ns : rt.getVendorNamespaces().entrySet()) {
                    assertEquals(ns.getValue(), doc.getNamespaceDeclarations().get(ns.getKey()), rt.getName() + " " + type);
                }
                assertEquals(rt.getNewDiagramTargetNamespace(), doc.getDom().getDocumentElement().getAttribute("targetNamespace"));
                assertTrue(rt.detect(doc).confidence() >= 90, rt.getName() + " should detect its own new diagram");
                assertEquals(0, schema.validate(doc).stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count(),
                        rt.getName() + " " + type);
            }
        }
        // Declaring twice never duplicates an attribute.
        String twice = com.bpmnstudio.core.template.BpmnTemplates.create(
                com.bpmnstudio.core.template.BpmnTemplates.TemplateType.EMPTY_PROCESS, "p", "P", true, null,
                Map.of("bpmn2", "urn:other", "activiti", ActivitiTargetRuntime.NS_ACTIVITI));
        assertEquals(1, twice.split("xmlns:bpmn2=", -1).length - 1);
        assertNotNull(BpmnDocument.fromString(twice));
    }
}
