package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.LossySerializationException;
import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * Verifies FR-04 (zero-loss XML preservation, byte-identical no-op save, read-only guard)
 * and NFR-08 (XXE/DTD rejection, depth limits, SVG sanitization).
 */
public class XmlSecurityAndPreservationTest {

    @Test
    void rejectsXxeAndDoctypeDeclarations() {
        String xxeXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE definitions [
                  <!ENTITY xxe SYSTEM "file:///etc/passwd">
                ]>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="D1">
                  <bpmn2:process id="P1" name="&xxe;"/>
                </bpmn2:definitions>
                """;
        assertThrows(IOException.class, () -> BpmnDocument.fromString(xxeXml),
                "XXE/DOCTYPE XML must be rejected by XmlSecurity");
    }

    @Test
    void rejectsExcessiveXmlNestingDepth() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        sb.append("<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" id=\"D1\">");
        for (int i = 0; i < 140; i++) {
            sb.append("<bpmn2:subProcess id=\"sp_").append(i).append("\">");
        }
        for (int i = 0; i < 140; i++) {
            sb.append("</bpmn2:subProcess>");
        }
        sb.append("</bpmn2:definitions>");

        assertThrows(IOException.class, () -> BpmnDocument.fromString(sb.toString()),
                "Nesting depth > 128 must be rejected");
    }

    @Test
    void sanitizesExportedSvg() {
        String hostileSvg = """
                <svg xmlns="http://www.w3.org/2000/svg" onload="alert(1)">
                  <script>alert('xss')</script>
                  <foreignObject><body><iframe src="https://evil.example"/></body></foreignObject>
                  <a href="javascript:alert(2)"><rect width="10" height="10" onclick="evil()"/></a>
                </svg>
                """;
        String clean = XmlSecurity.sanitizeSvg(hostileSvg);
        assertFalse(clean.contains("<script"), "Script tag must be stripped");
        assertFalse(clean.contains("foreignObject"), "foreignObject must be stripped");
        assertFalse(clean.contains("onload="), "Inline event handler must be stripped");
        assertFalse(clean.contains("onclick="), "Inline click handler must be stripped");
        assertFalse(clean.contains("javascript:"), "javascript: URI must be neutralized");
        assertTrue(clean.contains("<rect"), "Valid SVG shapes must remain intact");
    }

    @Test
    void noOpSaveIsByteIdentical() throws Exception {
        String legacyFormatted = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!-- Preserved header comment with custom spacing -->
                <bpmn2:definitions   xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                     xmlns:drools="http://www.jboss.org/drools"
                                     id="Def_Legacy" targetNamespace="http://www.jboss.org/drools">
                  <bpmn2:process id="Proc_1" drools:packageName="com.acme.legacy" isExecutable="true">
                    <bpmn2:startEvent id="Start_1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        byte[] raw = legacyFormatted.getBytes(StandardCharsets.UTF_8);
        BpmnDocument doc = BpmnDocument.load(raw);
        assertFalse(doc.isDirty());
        assertArrayEquals(raw, doc.toBytes(), "No-op save MUST return byte-identical content");
    }

    @Test
    void preservesVendorNamespacesExtensionsCommentsAndCdataAcrossGraphicalEdit() throws Exception {
        String original = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!-- Top-level business comment -->
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:drools="http://www.jboss.org/drools"
                                   xmlns:tns="http://example.org/custom-qname-ns"
                                   xmlns:vendor="http://example.org/unknown-vendor"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Def_1" targetNamespace="http://www.jboss.org/drools">
                  <bpmn2:itemDefinition id="Item_1" structureRef="tns:OrderPayload"/>
                  <bpmn2:process id="OrderProc" name="Order Process" drools:packageName="com.acme.orders" isExecutable="true">
                    <!-- Process comment -->
                    <bpmn2:startEvent id="Start_1"/>
                    <bpmn2:task id="Task_1" name="Validate" drools:taskName="OrderValidator" vendor:customFlag="keep-me">
                      <bpmn2:extensionElements>
                        <vendor:auditConfig mode="strict"/>
                      </bpmn2:extensionElements>
                    </bpmn2:task>
                    <bpmn2:endEvent id="End_1"/>
                    <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Task_1">
                      <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression"><![CDATA[amount > 100 && valid]]></bpmn2:conditionExpression>
                    </bpmn2:sequenceFlow>
                    <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="End_1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;

        // Simulated bpmn-js export that renamed Task_1 to "Validate Order" but dropped comments, vendor attrs,
        // extensionElements, unknown tns namespace, itemDefinition, and unwrapped CDATA:
        String rendererOutput = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   id="Def_1" targetNamespace="http://www.jboss.org/drools">
                  <bpmn2:process id="OrderProc" name="Order Process" isExecutable="true">
                    <bpmn2:startEvent id="Start_1"/>
                    <bpmn2:task id="Task_1" name="Validate Order"/>
                    <bpmn2:endEvent id="End_1"/>
                    <bpmn2:sequenceFlow id="Flow_1" sourceRef="Start_1" targetRef="Task_1">
                      <bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression">amount &gt; 100 &amp;&amp; valid</bpmn2:conditionExpression>
                    </bpmn2:sequenceFlow>
                    <bpmn2:sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="End_1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;

        BpmnDocument doc = BpmnDocument.fromString(original);
        doc.applyGraphicalXmlUpdate(rendererOutput);

        String mergedXml = doc.toXmlString();
        Element task = doc.findElementById("Task_1");
        assertEquals("Validate Order", task.getAttribute("name"), "Graphical rename should be applied");
        assertEquals("OrderValidator", task.getAttributeNS("http://www.jboss.org/drools", "taskName"),
                "jBPM drools:taskName attribute must survive");
        assertEquals("keep-me", task.getAttributeNS("http://example.org/unknown-vendor", "customFlag"),
                "Unknown vendor attribute must survive");
        assertTrue(doc.getNamespaceDeclarations().containsValue("http://example.org/custom-qname-ns"),
                "QName namespace declaration must survive");
        assertNotNull(doc.findElementById("Item_1"), "Protected root itemDefinition must survive");
        assertTrue(mergedXml.contains("vendor:auditConfig"), "Unknown extensionElements subtree must survive");
        assertTrue(mergedXml.contains("Top-level business comment"), "Top-level XML comment must survive");
        assertTrue(mergedXml.contains("Process comment"), "Inner XML comment must survive");
        assertTrue(mergedXml.contains("<![CDATA[amount > 100 && valid]]>"), "CDATA wrapper must survive");
    }

    @Test
    void choreographyOnlyOpensReadOnlyAndBlocksGraphicalMutation() throws Exception {
        String choreo = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Ch">
                  <bpmn2:choreography id="Choreo_1" name="Buyer Seller"/>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(choreo);
        assertTrue(doc.isGraphicalReadOnly(), "Choreography-only document must open read-only in graphical mode");
        assertThrows(LossySerializationException.class, () -> doc.applyGraphicalXmlUpdate(choreo));
    }

    @Test
    void invalidSourceXmlDoesNotCorruptInMemoryDocument() throws Exception {
        String valid = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Safe">
                  <bpmn2:process id="P_Safe" name="Safe"/>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(valid);
        assertThrows(IOException.class, () -> doc.replaceFromSourceXml("<broken><xml>"));
        assertNotNull(doc.findElementById("P_Safe"), "Valid in-memory DOM must remain intact after invalid source edit");
    }

    /**
     * A bpmn-js export (leading DOCTYPE, djs-group, text with entities and unicode, marker url(#...)) must survive
     * sanitization with its shapes and labels intact; only active content may be removed.
     */
    @Test
    void sanitizesRealisticBpmnJsExportWithoutLosingContent() throws Exception {
        String svg = """
                <?xml version="1.0" encoding="utf-8"?>
                <!-- created with bpmn-js / http://bpmn.io -->
                <!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN" "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd">
                <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="300" height="100" viewBox="0 0 300 100" version="1.1">
                  <defs>
                    <marker id="sequenceflow-end" viewBox="0 0 20 20" refX="11" refY="10" markerWidth="10" markerHeight="10" orient="auto"><path d="M 1 5 L 11 10 L 1 15 Z"/></marker>
                  </defs>
                  <g class="djs-group">
                    <g class="djs-element djs-shape" data-element-id="Task_1"><rect x="0" y="0" width="100" height="80" style="fill: white;"/><text>Approve &amp; Sign – Zürich 日本</text></g>
                    <g class="djs-element djs-connection"><path d="M 100 40 L 200 40" marker-end="url(#sequenceflow-end)" xlink:href="#Task_1" style="stroke: black;"/></g>
                  </g>
                </svg>
                """;
        String clean = XmlSecurity.sanitizeSvg(svg);

        assertTrue(clean.startsWith("<?xml"), clean);
        assertTrue(clean.contains("created with bpmn-js"), "leading comment must be kept");
        assertFalse(clean.contains("DOCTYPE"), "DOCTYPE must be removed");
        assertTrue(clean.contains("class=\"djs-group\""));
        assertTrue(clean.contains("<marker") && clean.contains("marker-end=\"url(#sequenceflow-end)\""));
        assertTrue(clean.contains("xlink:href=\"#Task_1\""), "fragment references must be kept");

        org.w3c.dom.Document parsed = XmlSecurity.parseSecurely(clean.getBytes(StandardCharsets.UTF_8));
        org.w3c.dom.NodeList texts = parsed.getElementsByTagName("text");
        assertEquals(1, texts.getLength());
        assertEquals("Approve & Sign – Zürich 日本", texts.item(0).getTextContent());
        assertEquals(1, parsed.getElementsByTagName("rect").getLength());
    }

    @Test
    void sanitizerRejectsDoctypeWithInternalSubset() {
        String entities = "<!DOCTYPE svg [<!ENTITY x 'y'>]><svg xmlns=\"http://www.w3.org/2000/svg\">&x;</svg>";
        assertThrows(IllegalArgumentException.class, () -> XmlSecurity.sanitizeSvg(entities));
    }
}
