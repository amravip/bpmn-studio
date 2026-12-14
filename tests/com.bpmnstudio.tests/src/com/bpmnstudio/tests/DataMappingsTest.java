package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.DataMappings;
import com.bpmnstudio.core.properties.DataMappings.Input;
import com.bpmnstudio.core.properties.DataMappings.MappingKind;
import com.bpmnstudio.core.properties.DataMappings.Output;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.ExpressionVariables;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.ProcessVariables.Style;
import com.bpmnstudio.core.properties.ProcessVariables.Variable;

/** Data mappings, process variables, auto-declaration and expression variable types (FR data mapping). */
public class DataMappingsTest {

    private static final String FLOWABLE_NS = "http://flowable.org/bpmn";

    private static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" id="Defs"
                targetNamespace="http://example.com/test">
              <bpmn2:itemDefinition id="_amountItem" structureRef="Integer"/>
              <bpmn2:process id="P" isExecutable="true">
                <bpmn2:property id="amount" name="amount" itemSubjectRef="_amountItem"/>
                <bpmn2:property id="status"/>
                <bpmn2:serviceTask id="Task_1" name="Work"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    @Test
    void propertyStyleReadsTypesAndFallsBackToIdForName() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        List<Variable> vars = ProcessVariables.read(doc, "P", Style.PROPERTY, null);
        assertEquals(2, vars.size());
        assertEquals("amount", vars.get(0).name());
        assertEquals("Integer", vars.get(0).type());
        assertEquals("status", vars.get(1).name(), "blank name falls back to id");
        assertEquals("", vars.get(1).type());
        assertEquals(0, vars.get(0).ref());
        assertEquals(1, vars.get(1).ref());
    }

    @Test
    void propertyWriteCreatesItemDefinitionAndUndoRedoRestoresIt() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(ProcessVariables.write(doc, "P", Style.PROPERTY, null, null, List.of(
                new Variable("amount", "Integer", "", 0),
                new Variable("status", "String", "", 1),
                new Variable("note", "String", "", -1))));

        assertEquals("_noteItem", propertyEl(doc, "note").getAttribute("itemSubjectRef"));
        assertEquals("String", ItemStructure.of(doc, "_noteItem"));
        assertEquals("_statusItem", propertyEl(doc, "status").getAttribute("itemSubjectRef"));
        assertEquals("_amountItem", propertyEl(doc, "amount").getAttribute("itemSubjectRef"));

        stack.undo();
        assertNull(doc.findElementById("_noteItem"), "undo removes the new item definition");
        assertNull(doc.findElementById("note"));
        assertEquals("", propertyEl(doc, "status").getAttribute("itemSubjectRef"));

        stack.redo();
        assertEquals("String", ItemStructure.of(doc, "_noteItem"), "redo restores the item definition");
        assertNotNull(doc.findElementById("note"));
    }

    @Test
    void removingPropertyPrunesItemDefinitionThatBecameUnreferenced() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        stackOf(doc).execute(ProcessVariables.write(doc, "P", Style.PROPERTY, null, null,
                List.of(new Variable("status", "", "", 1))));
        assertNull(doc.findElementById("amount"));
        assertNull(doc.findElementById("_amountItem"), "unreferenced item definition is pruned");
        assertNotNull(doc.findElementById("status"));
    }

    @Test
    void dataObjectStyleWritesXsdTypesAndVendorInitialValues() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        stackOf(doc).execute(ProcessVariables.write(doc, "P", Style.DATA_OBJECT, FLOWABLE_NS, "flowable", List.of(
                new Variable("order", "String", "ACME-1", -1),
                new Variable("count", "Integer", "5", -1))));

        Element order = doc.findElementById("order");
        assertEquals("dataObject", order.getLocalName());
        assertEquals("xsd:string", order.getAttribute("itemSubjectRef"));
        assertEquals("xsd:int", doc.findElementById("count").getAttribute("itemSubjectRef"));
        assertEquals("http://www.w3.org/2001/XMLSchema", doc.getDefinitionsElement().getAttribute("xmlns:xsd"),
                "the XSD prefix is declared on definitions when missing");

        List<Variable> back = ProcessVariables.read(doc, "P", Style.DATA_OBJECT, FLOWABLE_NS);
        assertEquals(2, back.size());
        assertEquals("ACME-1", back.get(0).initialValue());
        assertEquals("5", back.get(1).initialValue());
        assertEquals("xsd:int", back.get(1).type());
    }

    @Test
    void initialValueWithoutVendorNamespaceIsRejected() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        assertThrows(IllegalArgumentException.class, () -> ProcessVariables.write(doc, "P", Style.DATA_OBJECT, null,
                null, List.of(new Variable("order", "String", "x", -1))));
    }

    @Test
    void dataMappingsRoundTripBuildsIoSpecificationAndAssociations() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        List<Input> ins = List.of(
                new Input("amount", "Integer", MappingKind.VARIABLE, "amount", "", -1),
                new Input("mode", "String", MappingKind.VALUE, "", "fast", -1));
        List<Output> outs = List.of(new Output("result", "String", "status", -1));
        stack.execute(DataMappings.write(doc, "Task_1", ins, outs));

        Element task = doc.findElementById("Task_1");
        Element io = BpmnXml.findChild(task, "ioSpecification");
        assertNotNull(io);
        assertEquals(2, BpmnXml.findChildren(io, "dataInput").size());
        assertEquals(1, BpmnXml.findChildren(io, "inputSet").size());
        assertEquals(1, BpmnXml.findChildren(io, "outputSet").size());
        assertEquals(List.of("dataInput", "dataInput", "dataOutput", "inputSet", "outputSet"),
                BpmnXml.bpmnChildren(io).stream().map(Element::getLocalName).toList());

        List<Input> readIns = DataMappings.inputs(doc, "Task_1");
        assertEquals(2, readIns.size());
        assertEquals("amount", readIns.get(0).name());
        assertEquals("Integer", readIns.get(0).type());
        assertEquals(MappingKind.VARIABLE, readIns.get(0).mapping());
        assertEquals("amount", readIns.get(0).variable());
        assertEquals(MappingKind.VALUE, readIns.get(1).mapping());
        assertEquals("fast", readIns.get(1).value());

        List<Output> readOuts = DataMappings.outputs(doc, "Task_1");
        assertEquals(1, readOuts.size());
        assertEquals("result", readOuts.get(0).name());
        assertEquals("status", readOuts.get(0).variable());

        assertEquals("Task_1_amountInput", BpmnXml.findChildren(io, "dataInput").get(0).getAttribute("id"),
                "new ids follow <ElementId>_<Name>Input");
        Element assign = BpmnXml.findChild(BpmnXml.findChildren(task, "dataInputAssociation").get(1), "assignment");
        assertEquals("fast", BpmnXml.findChild(assign, "from").getTextContent());
        assertEquals("Task_1_modeInput", BpmnXml.findChild(assign, "to").getTextContent());
        assertEquals("http://www.w3.org/2001/XMLSchema-instance",
                doc.getDefinitionsElement().getAttribute("xmlns:xsi"));

        stack.undo();
        assertNull(BpmnXml.findChild(doc.findElementById("Task_1"), "ioSpecification"));
        stack.redo();
        assertEquals(2, DataMappings.inputs(doc, "Task_1").size());
    }

    @Test
    void serializedOutputIsHandFormatted() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(ProcessVariables.write(doc, "P", Style.PROPERTY, null, null, List.of(
                new Variable("amount", "Integer", "", 0),
                new Variable("status", "String", "", 1),
                new Variable("note", "String", "", -1))));
        stack.execute(DataMappings.write(doc, "Task_1",
                List.of(new Input("amount", "Integer", MappingKind.VARIABLE, "amount", "", -1),
                        new Input("mode", "String", MappingKind.VALUE, "", "fast", -1)),
                List.of(new Output("result", "String", "status", -1))));
        String xml = doc.toXmlString();
        assertHandFormatted(xml);
        assertTrue(xml.contains("\n      <bpmn2:ioSpecification>\n        <bpmn2:dataInput "),
                "new children are indented one step under their parent: " + xml);
    }

    /** Hand-formatted XML: no two tags share a line, and no root element sits on the line of its parent's tag. */
    static void assertHandFormatted(String xml) {
        for (String line : xml.split("\n")) {
            assertFalse(line.matches(".*</[^>]+>\\s*<.*"), "closing and opening tags share a line: " + line);
            assertFalse(line.matches(".*/>\\s*<.*"), "self-closing tag followed by a tag on one line: " + line);
            assertFalse(line.matches(".*<bpmn2:(process|task|definitions)[^>]*>\\s*<.*"),
                    "parent tag and child share a line: " + line);
        }
    }

    @Test
    void undeclaredVariablesAreDeclaredInTheSameCommandWithTheRowType() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(DataMappings.write(doc, "Task_1",
                List.of(new Input("customerId", "String", MappingKind.VARIABLE, "customerId", "", -1)),
                List.of(new Output("approved", "Boolean", "approved", -1))));

        assertEquals("String", ItemStructure.of(doc, "_customerIdItem"));
        assertEquals("customerId", propertyEl(doc, "customerId").getAttribute("name"));
        assertEquals("Boolean", ItemStructure.of(doc, propertyEl(doc, "approved").getAttribute("itemSubjectRef")));

        stack.undo();
        assertNull(doc.findElementById("customerId"));
        assertNull(doc.findElementById("approved"));
        assertNull(doc.findElementById("_customerIdItem"));
    }

    @Test
    void reusedDataInputKeepsUnknownAttributesAndRemovalDropsIoSpecification() throws Exception {
        String xml = FIXTURE.replace("<bpmn2:serviceTask id=\"Task_1\" name=\"Work\"/>",
                "<bpmn2:serviceTask id=\"Task_1\" name=\"Work\">"
                        + "<bpmn2:ioSpecification id=\"io\"><bpmn2:dataInput id=\"Task_1_xInput\" name=\"x\""
                        + " keepMe=\"yes\"/><bpmn2:inputSet id=\"is\"/><bpmn2:outputSet id=\"os\"/>"
                        + "</bpmn2:ioSpecification></bpmn2:serviceTask>");
        BpmnDocument doc = BpmnDocument.fromString(xml);
        List<Input> read = DataMappings.inputs(doc, "Task_1");
        assertEquals(1, read.size());
        assertEquals(MappingKind.NONE, read.get(0).mapping());

        stackOf(doc).execute(DataMappings.write(doc, "Task_1",
                List.of(new Input("x", "", MappingKind.VALUE, "", "42", 0)), List.of()));
        assertEquals("Task_1_xInput", doc.findElementById("Task_1_xInput").getAttribute("id"));
        assertEquals("yes", doc.findElementById("Task_1_xInput").getAttribute("keepMe"));

        stackOf(doc).execute(DataMappings.write(doc, "Task_1", List.of(), List.of()));
        assertNull(BpmnXml.findChild(doc.findElementById("Task_1"), "ioSpecification"));
        assertNull(doc.findElementById("Task_1_xInput"));
    }

    @Test
    void expressionVariablesUseRealTypesAndIdFallback() throws Exception {
        String xml = FIXTURE.replace("<bpmn2:serviceTask id=\"Task_1\" name=\"Work\"/>",
                "<bpmn2:dataObject id=\"order\" name=\"order\" itemSubjectRef=\"xsd:int\"/>"
                        + "<bpmn2:serviceTask id=\"Task_1\" name=\"Work\"/>");
        BpmnDocument doc = BpmnDocument.fromString(xml);
        List<ExpressionVariable> vars = ExpressionVariables.standard(doc, "Task_1");
        assertEquals("Integer", find(vars, "amount").type());
        assertEquals("Process property", find(vars, "status").type(), "untyped property keeps its label");
        assertEquals("status", find(vars, "status").name(), "blank name falls back to id");
        assertEquals("Integer", find(vars, "order").type(), "data object type is the display type of the XSD");
    }

    @Test
    void expressionVariablesTypeFollowsDocumentDeclarationAfterWrite() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        stackOf(doc).execute(ProcessVariables.write(doc, "P", Style.PROPERTY, null, null,
                List.of(new Variable("amount", "Long", "", 0), new Variable("status", "", "", 1))));
        assertEquals("Long", find(ExpressionVariables.standard(doc, "Task_1"), "amount").type());
    }

    // ------------------------------------------------------------ helpers

    private static CommandStack stackOf(BpmnDocument doc) {
        return new CommandStack();
    }

    private static Element propertyEl(BpmnDocument doc, String id) {
        return doc.findElementById(id);
    }

    private static ExpressionVariable find(List<ExpressionVariable> vars, String name) {
        return vars.stream().filter(v -> v.name().equals(name)).findFirst().orElseThrow();
    }

    /** Structure of a root item definition, for assertions. */
    private static final class ItemStructure {
        static String of(BpmnDocument doc, String id) {
            Element el = doc.findElementById(id);
            return el == null ? null : el.getAttribute("structureRef");
        }
    }
}
