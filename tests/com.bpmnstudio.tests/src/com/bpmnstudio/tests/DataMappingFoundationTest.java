package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.TableRows;

/** Verifies the engine-neutral table helpers, XSD ordering for data mapping children, and id renames. */
public class DataMappingFoundationTest {

    private static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" id="Defs"
                targetNamespace="http://example.com/test">
              <bpmn2:process id="P" isExecutable="true">
                <bpmn2:laneSet id="LS"/>
                <bpmn2:serviceTask id="Task_1" name="Work">
                  <bpmn2:ioSpecification id="IO_1">
                    <bpmn2:dataInput id="Task_1_xInput" name="x"/>
                    <bpmn2:inputSet id="InSet">
                      <bpmn2:dataInputRefs>Task_1_xInput</bpmn2:dataInputRefs>
                    </bpmn2:inputSet>
                    <bpmn2:outputSet id="OutSet"/>
                  </bpmn2:ioSpecification>
                </bpmn2:serviceTask>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    @Test
    void tableRowsReuseReferencedOriginalsAndCreateOthers() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        Element process = doc.findElementById("P");
        Element lane = BpmnXml.findChild(process, "laneSet");
        Element created = BpmnXml.createChild(process, "property");
        List<Element> originals = List.of(lane);

        Row reused = TableRows.withRef(Map.of("name", "first"), List.of(), 0);
        Row fresh = new Row(Map.of("name", "second"));
        List<Element> out = TableRows.rewrite(originals, List.of(reused, fresh, reused),
                () -> created, (el, row) -> el.setAttribute("seen", row.get("name")));

        assertEquals(3, out.size());
        assertSame(lane, out.get(0), "valid _ref reuses the original element");
        assertSame(created, out.get(1), "row without _ref gets a new element");
        assertNotSame(lane, out.get(2), "an original is reused at most once");
        assertEquals("first", lane.getAttribute("seen"));
        assertEquals(0, TableRows.refIndex(reused, 1));
        assertEquals(-1, TableRows.refIndex(reused, 0), "stale index is rejected");
        assertEquals(-1, TableRows.refIndex(fresh, 1));
    }

    @Test
    void tableRowsKeyIgnoresHiddenCellsAndEmptyValues() {
        Row a = TableRows.withRef(Map.of("name", "x", "value", ""), List.of(), 4);
        Row b = new Row(Map.of("name", "x"));
        assertEquals(TableRows.key(List.of(a)), TableRows.key(List.of(b)));
        assertNotEquals(TableRows.key(List.of(a)), TableRows.key(List.of(new Row(Map.of("name", "y")))));
    }

    @Test
    void processChildrenFollowSchemaOrderWithIoSpecificationBeforeLaneSet() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        Element process = doc.findElementById("P");
        BpmnXml.ensureChild(process, "ioSpecification");
        BpmnXml.createChild(process, "property");
        assertEquals(List.of("ioSpecification", "property", "laneSet", "serviceTask"), localNames(process));
    }

    @Test
    void repeatableChildrenAreInsertedInSchemaSlotAfterExistingSameSlotChildren() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        Element io = BpmnXml.findChild(doc.findElementById("Task_1"), "ioSpecification");
        Element second = BpmnXml.createChild(io, "dataInput");
        second.setAttribute("id", "Task_1_yInput");
        assertEquals(List.of("dataInput", "dataInput", "inputSet", "outputSet"), localNames(io));
        assertEquals("Task_1_yInput", BpmnXml.findChildren(io, "dataInput").get(1).getAttribute("id"));
    }

    @Test
    void dataInputAssociationIsPlacedAfterIoSpecificationInActivity() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        Element task = doc.findElementById("Task_1");
        BpmnXml.createChild(task, "dataInputAssociation");
        BpmnXml.ensureChild(task, "ioSpecification");
        assertEquals(List.of("ioSpecification", "dataInputAssociation"), localNames(task));
    }

    @Test
    void renameUpdatesDataInputRefsAndUndoRestoresThem() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(new RenameIdCommand(doc, "Task_1_xInput", "Task_1_customerInput"));
        Element inputSet = doc.findElementById("InSet");
        assertEquals("Task_1_customerInput",
                BpmnXml.findChild(inputSet, "dataInputRefs").getTextContent());
        assertNotNull(doc.findElementById("Task_1_customerInput"));

        stack.undo();
        assertEquals("Task_1_xInput", BpmnXml.findChild(doc.findElementById("InSet"), "dataInputRefs")
                .getTextContent());
        assertNotNull(doc.findElementById("Task_1_xInput"));
    }

    private static List<String> localNames(Element parent) {
        List<String> out = new ArrayList<>();
        for (Element c : BpmnXml.bpmnChildren(parent)) {
            out.add(c.getLocalName());
        }
        return out;
    }
}
