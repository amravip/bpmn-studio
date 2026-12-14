package com.bpmnstudio.engine.compat;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.ProcessVariables.Style;
import com.bpmnstudio.core.properties.ProcessVariables.Variable;

/**
 * Process data objects written by core {@link ProcessVariables} in the {@link Style#DATA_OBJECT} style, parsed by the
 * real Activiti and Flowable BpmnXMLConverter. Checks the XSD item types and the vendor {@code value} extension.
 * The engine version pair comes from the pom system properties, as in the other compat tests.
 */
class DataObjectCompatTest {

    private static final String PROCESS_ID = "Compat_DataObjects";
    private static final String ACTIVITI_NS = "http://activiti.org/bpmn";
    private static final String FLOWABLE_NS = "http://flowable.org/bpmn";

    private static final String BASE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                               id="Definitions_DataObjects" targetNamespace="http://example.com/compat">
              <bpmn2:process id="Compat_DataObjects" name="Data objects" isExecutable="true">
                <bpmn2:startEvent id="Start_1"><bpmn2:outgoing>Flow_1</bpmn2:outgoing></bpmn2:startEvent>
                <bpmn2:endEvent id="End_1"><bpmn2:incoming>Flow_1</bpmn2:incoming></bpmn2:endEvent>
                <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="End_1"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    @Test
    void activitiConverterParsesCoreWrittenDataObjectsWithTypesAndInitialValues() throws Exception {
        byte[] xml = dataObjectXml(ACTIVITI_NS, "activiti");
        org.activiti.bpmn.model.BpmnModel model = ActivitiConverterCompatTest.parse(xml, false);
        org.activiti.bpmn.model.Process process = model.getMainProcess();
        assertNotNull(process, "activiti " + Versions.ACTIVITI + ": no executable process");
        List<org.activiti.bpmn.model.ValuedDataObject> objects = process.getDataObjects();
        assertEquals(3, objects.size(), "activiti " + Versions.ACTIVITI + ": data objects parsed");
        assertEquals("ACME-1", value(objects, "order"), "string initial value");
        assertEquals(5, value(objects, "count"), "int initial value");
        assertInstanceOf(Date.class, value(objects, "when"), "datetime initial value");
    }

    @Test
    void flowableConverterParsesCoreWrittenDataObjectsWithTypesAndInitialValues() throws Exception {
        byte[] xml = dataObjectXml(FLOWABLE_NS, "flowable");
        org.flowable.bpmn.model.BpmnModel model = FlowableConverterCompatTest.parse(xml, false);
        org.flowable.bpmn.model.Process process = model.getMainProcess();
        assertNotNull(process, "flowable " + Versions.FLOWABLE + ": no executable process");
        List<org.flowable.bpmn.model.ValuedDataObject> objects = process.getDataObjects();
        assertEquals(3, objects.size(), "flowable " + Versions.FLOWABLE + ": data objects parsed");
        assertEquals("ACME-1", fValue(objects, "order"), "string initial value");
        assertEquals(5, fValue(objects, "count"), "int initial value");
        assertInstanceOf(Date.class, fValue(objects, "when"), "datetime initial value");
    }

    /** Builds the process with three data objects through core ProcessVariables, then saves it. */
    private static byte[] dataObjectXml(String valueNs, String prefix) throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(BASE);
        new CommandStack().execute(ProcessVariables.write(doc, PROCESS_ID, Style.DATA_OBJECT, valueNs, prefix,
                List.of(
                        new Variable("order", "String", "ACME-1", -1),
                        new Variable("count", "Integer", "5", -1),
                        new Variable("when", "java.util.Date", "2026-01-02T03:04:05", -1))));
        String xml = new String(doc.toBytes(), StandardCharsets.UTF_8);
        assertTrue(xml.contains("itemSubjectRef=\"xsd:string\""), "string data object uses xsd:string");
        assertTrue(xml.contains("itemSubjectRef=\"xsd:int\""), "integer data object uses xsd:int");
        return xml.getBytes(StandardCharsets.UTF_8);
    }

    private static Object value(List<org.activiti.bpmn.model.ValuedDataObject> objects, String id) {
        return objects.stream().filter(o -> id.equals(o.getId())).findFirst()
                .orElseThrow(() -> new AssertionError("data object missing after parse: " + id)).getValue();
    }

    private static Object fValue(List<org.flowable.bpmn.model.ValuedDataObject> objects, String id) {
        return objects.stream().filter(o -> id.equals(o.getId())).findFirst()
                .orElseThrow(() -> new AssertionError("data object missing after parse: " + id)).getValue();
    }
}
