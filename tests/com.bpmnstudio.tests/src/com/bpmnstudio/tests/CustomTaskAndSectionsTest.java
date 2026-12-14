package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * Custom task initialisation (ITargetRuntime#customTaskInitializer) and the process variable and data mapping sections
 * of the runtimes, exercised through the same commands the editor executes.
 */
public class CustomTaskAndSectionsTest {

    private static final String DROOLS = "http://www.jboss.org/drools";

    private static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                xmlns:drools="http://www.jboss.org/drools" id="Defs" targetNamespace="http://www.jboss.org/drools">
              <bpmn2:process id="P" isExecutable="true">
                <bpmn2:property id="amount" name="amount"/>
                <bpmn2:task id="Task_1" name="Pay"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    @Test
    void customTaskDefaultsAndInitialIoUndoInOneStep() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        JbpmTargetRuntime runtime = new JbpmTargetRuntime();
        CustomTaskDescriptor task = new CustomTaskDescriptor("jbpm.test.Pay", "Pay", "Test", "task",
                Map.of("drools:taskName", "Pay"), Map.of("Amount", "Integer"), Map.of("Result", "String"), "");
        ICommand initializer = runtime.customTaskInitializer(doc, "Task_1", task);
        assertNotNull(initializer, "a descriptor with parameters yields a command");

        CommandStack stack = new CommandStack();
        stack.executeCompound("Set Pay defaults", List.of(
                new SetAttributeCommand(doc, "Task_1", DROOLS, "drools:taskName", "taskName", "Pay"),
                initializer));

        Element task1 = doc.findElementById("Task_1");
        assertEquals("Pay", task1.getAttributeNS(DROOLS, "taskName"));
        Element io = BpmnXml.findChild(task1, "ioSpecification");
        assertNotNull(io);
        assertEquals("Amount", BpmnXml.findChild(io, "dataInput").getAttribute("name"));
        assertEquals("Result", BpmnXml.findChild(io, "dataOutput").getAttribute("name"));

        stack.undo();
        // Undo replaces the definitions root, so the element must be looked up again.
        assertFalse(doc.findElementById("Task_1").hasAttributeNS(DROOLS, "taskName"),
                "one undo removes the default attribute");
        assertNull(BpmnXml.findChild(doc.findElementById("Task_1"), "ioSpecification"), "and the data inputs/outputs");
        stack.redo();
        assertNotNull(BpmnXml.findChild(doc.findElementById("Task_1"), "ioSpecification"));
    }

    @Test
    void initializerIsNullForNullOrEmptyDescriptors() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        JbpmTargetRuntime runtime = new JbpmTargetRuntime();
        assertNull(runtime.customTaskInitializer(doc, "Task_1", null));
        assertNull(runtime.customTaskInitializer(doc, "Task_1", new CustomTaskDescriptor("x", "X", "c", "task",
                Map.of(), Map.of(), Map.of(), "")));
    }

    @Test
    void jbpmSectionsOfAProcessAndATaskUseTheMappingTables() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<PropertySection> processSections = new JbpmTargetRuntime().getPropertySections(doc, "P");
        assertEquals(List.of("jbpm.processVariables"), ids(processSections));
        List<PropertySection> taskSections = new JbpmTargetRuntime().getPropertySections(doc, "Task_1");
        assertEquals(List.of("jbpm.dataInputs", "jbpm.dataOutputs"), ids(taskSections));
        assertTrue(new JbpmTargetRuntime().getPropertySections(doc, "amount").isEmpty());
    }

    @Test
    void dataInputTableWritesMappingsAndUndoesThem() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        TableField inputs = table(new JbpmTargetRuntime().getPropertySections(doc, "Task_1").get(0));
        assertTrue(inputs.rows().get().isEmpty());

        Row row = new Row(Map.of("name", "Amount", "type", "Integer", "mapping", "VARIABLE", "variable", "amount",
                "value", ""));
        ICommand write = inputs.setter().apply(List.of(row));
        assertNotNull(write);
        stack.execute(write);

        List<Row> rows = table(new JbpmTargetRuntime().getPropertySections(doc, "Task_1").get(0)).rows().get();
        assertEquals(1, rows.size());
        assertEquals("amount", rows.get(0).get("variable"));
        assertEquals("Integer", rows.get(0).get("type"));
        assertEquals("VARIABLE", rows.get(0).get("mapping"));

        stack.undo();
        assertTrue(new JbpmTargetRuntime().getPropertySections(doc, "Task_1").get(0) instanceof PropertySection s
                && table(s).rows().get().isEmpty());
    }

    @Test
    void unchangedRowsProduceNoCommand() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        TableField variables = table(new JbpmTargetRuntime().getPropertySections(doc, "P").get(0));
        assertNull(variables.setter().apply(variables.rows().get()), "no change means no undo entry");
    }

    @Test
    void processVariablesTableOfTheGenericRuntimeEditsAndUndoes() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        List<PropertySection> sections = new GenericBpmnRuntime().getPropertySections(doc, "P");
        assertEquals(List.of("generic.processVariables"), ids(sections));
        TableField table = table(sections.get(0));
        List<Row> rows = table.rows().get();
        assertEquals(1, rows.size());
        assertEquals("amount", rows.get(0).get("name"));

        List<Row> edited = List.of(rows.get(0),
                new Row(Map.of("name", "note", "type", "String")));
        stack.execute(table.setter().apply(edited));
        assertNotNull(doc.findElementById("note"));
        assertEquals("_noteItem", doc.findElementById("note").getAttribute("itemSubjectRef"));
        stack.undo();
        assertNull(doc.findElementById("note"));
        assertNull(doc.findElementById("_noteItem"));
    }

    @Test
    void flowableProcessSectionOffersDataObjectsWithAnInitialValueColumn() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        PropertySection objects = new FlowableTargetRuntime().getPropertySections(doc, "P").stream()
                .filter(s -> "Data objects".equals(s.title())).findFirst().orElseThrow();
        TableField table = table(objects);
        assertEquals(List.of("name", "type", "value"),
                table.columns().stream().map(PropertyField.Column::key).toList());
    }

    private static List<String> ids(List<PropertySection> sections) {
        return sections.stream().map(PropertySection::id).toList();
    }

    private static TableField table(PropertySection section) {
        return (TableField) section.fields().get(0);
    }
}
