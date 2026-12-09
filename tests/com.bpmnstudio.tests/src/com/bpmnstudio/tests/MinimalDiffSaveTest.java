package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ElementEditCommand;

/**
 * Minimal-diff saving: after an edit, only the edited lines (and inserted lines) may change (ADR-003).
 */
public class MinimalDiffSaveTest {

    private static final String BPMN2 = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final String ACTIVITI = "http://activiti.org/bpmn";

    /** Activiti-style file: 4-space indent, non-alphabetical attributes, multi-line start tag, comment, CDATA. */
    private static final String LF_SOURCE = """
            <?xml version='1.0' encoding='UTF-8'?>
            <!-- Exported by the Activiti modeler -->
            <bpmn2:definitions xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" id="Definitions_1"
                xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" targetNamespace="http://example.org/test"
                xmlns:activiti="http://activiti.org/bpmn" xmlns:acme="http://example.org/acme" typeLanguage="http://www.w3.org/2001/XMLSchema">
                <bpmn2:process id="orderProcess" name="Order &amp; Ship" isExecutable="true">
                    <bpmn2:startEvent id="start" name="Start"/>
                    <bpmn2:serviceTask id="validate" name="Validate order" activiti:class="com.acme.Validator" acme:priority="5">
                        <bpmn2:documentation>Checks &lt;stock&gt; &amp; price</bpmn2:documentation>
                    </bpmn2:serviceTask>
                    <bpmn2:scriptTask id="script" name="Calc" scriptFormat="groovy">
                        <bpmn2:script><![CDATA[println "x" && y > 1]]></bpmn2:script>
                    </bpmn2:scriptTask>
                    <bpmn2:serviceTask id="ship" name="Ship" activiti:class="com.acme.Shipper"/>
                    <bpmn2:endEvent id="end"/>
                    <bpmn2:sequenceFlow id="flow1" sourceRef="start" targetRef="validate"/>
                </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static String crlf(String lf) {
        return lf.replace("\n", "\r\n");
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] b) {
        return new String(b, StandardCharsets.UTF_8);
    }

    private static List<String> lines(String s) {
        return new ArrayList<>(Arrays.asList(s.split("\r?\n", -1)));
    }

    private static void addListener(CommandStack stack, BpmnDocument doc) throws Exception {
        stack.execute(new ElementEditCommand(doc, "Add audit listener", "ship", el -> {
            Document d = el.getOwnerDocument();
            Element ext = d.createElementNS(BPMN2, "bpmn2:extensionElements");
            el.insertBefore(ext, el.getFirstChild());
            Element listener = d.createElementNS(ACTIVITI, "activiti:executionListener");
            listener.setAttribute("event", "start");
            listener.setAttribute("class", "com.acme.Audit");
            ext.appendChild(listener);
        }));
    }

    /** Every original line must appear, in order, in the output; returns the inserted (extra) output lines. */
    private static List<String> insertedLines(List<String> original, List<String> output) {
        List<String> inserted = new ArrayList<>();
        int o = 0;
        for (String line : output) {
            if (o < original.size() && line.equals(original.get(o))) {
                o++;
            } else {
                inserted.add(line);
            }
        }
        assertEquals(original.size(), o, "every original line must survive in order");
        return inserted;
    }

    @Test
    void singleAttributeChangeTouchesExactlyOneLine() throws Exception {
        byte[] raw = bytes(crlf(LF_SOURCE));
        BpmnDocument doc = BpmnDocument.load(raw);
        new CommandStack().execute(new SetAttributeCommand(doc, "validate", "name", "Validate order v2"));

        String out = text(doc.toBytes());
        List<String> before = lines(text(raw));
        List<String> after = lines(out);
        assertEquals(before.size(), after.size(), "no lines may be added or removed");
        int changed = 0;
        for (int i = 0; i < before.size(); i++) {
            if (!before.get(i).equals(after.get(i))) {
                changed++;
                assertTrue(after.get(i).contains("name=\"Validate order v2\""), after.get(i));
                assertTrue(after.get(i).contains("activiti:class=\"com.acme.Validator\" acme:priority=\"5\">"),
                        "other attributes keep their order: " + after.get(i));
            }
        }
        assertEquals(1, changed, "exactly one line may differ");
        assertTrue(out.startsWith("<?xml version='1.0' encoding='UTF-8'?>\r\n"), "declaration kept verbatim");
    }

    @Test
    void newExtensionElementInsertsOnlyIndentedLines() throws Exception {
        byte[] raw = bytes(crlf(LF_SOURCE));
        BpmnDocument doc = BpmnDocument.load(raw);
        CommandStack stack = new CommandStack();
        addListener(stack, doc);

        String out = text(doc.toBytes());
        // The self-closing <serviceTask id="ship"/> must become an open tag: that one original line changes.
        List<String> original = lines(text(raw));
        original.replaceAll(l -> l.endsWith("activiti:class=\"com.acme.Shipper\"/>")
                ? l.substring(0, l.length() - 2) + ">" : l);
        List<String> inserted = insertedLines(original, lines(out));
        assertEquals(List.of(
                "            <bpmn2:extensionElements>",
                "                <activiti:executionListener class=\"com.acme.Audit\" event=\"start\"/>",
                "            </bpmn2:extensionElements>",
                "        </bpmn2:serviceTask>"), inserted,
                "only the new lines appear, indented in 4-space steps under the serviceTask line");
        assertTrue(out.contains("<bpmn2:serviceTask id=\"ship\" name=\"Ship\" activiti:class=\"com.acme.Shipper\">\r\n"
                + "            <bpmn2:extensionElements>"), "parent start tag is opened, not self-closed");
        assertTrue(out.contains("            </bpmn2:extensionElements>\r\n"
                + "        </bpmn2:serviceTask>\r\n"), "parent closing tag moved onto its own line");
    }

    @Test
    void undoRestoresOriginalBytes() throws Exception {
        byte[] raw = bytes(crlf(LF_SOURCE));
        BpmnDocument doc = BpmnDocument.load(raw);
        CommandStack stack = new CommandStack();
        addListener(stack, doc);
        stack.execute(new SetAttributeCommand(doc, "validate", "name", "Renamed"));

        stack.undo();
        stack.undo();
        assertEquals(text(raw), text(doc.toBytes()), "undo of every edit reproduces the original bytes exactly");

        stack.redo();
        stack.redo();
        String redone = text(doc.toBytes());
        assertTrue(redone.contains("<activiti:executionListener class=\"com.acme.Audit\" event=\"start\"/>"));
        assertTrue(redone.contains("name=\"Renamed\""));
    }

    @Test
    void loadEditSaveReloadSaveIsStable() throws Exception {
        BpmnDocument doc = BpmnDocument.load(bytes(crlf(LF_SOURCE)));
        CommandStack stack = new CommandStack();
        addListener(stack, doc);
        stack.execute(new SetAttributeCommand(doc, "start", "name", "Begin"));
        byte[] first = doc.toBytes();

        byte[] second = BpmnDocument.serializeDom(BpmnDocument.load(first).getDom(), StandardCharsets.UTF_8);
        byte[] third = BpmnDocument.serializeDom(BpmnDocument.load(second).getDom(), StandardCharsets.UTF_8);
        assertEquals(text(first), text(second), "re-serializing a saved file must not change it");
        assertEquals(text(second), text(third), "no blank-line or attribute growth across cycles");
    }

    @Test
    void crlfSourceStaysCrlfAndLfSourceStaysLf() throws Exception {
        BpmnDocument crlfDoc = BpmnDocument.load(bytes(crlf(LF_SOURCE)));
        addListener(new CommandStack(), crlfDoc);
        String crlfOut = text(crlfDoc.toBytes());
        assertEquals(crlfOut.split("\n", -1).length - 1, crlfOut.split("\r\n", -1).length - 1,
                "every newline in a CRLF file is CRLF");

        BpmnDocument lfDoc = BpmnDocument.load(bytes(LF_SOURCE));
        addListener(new CommandStack(), lfDoc);
        String lfOut = text(lfDoc.toBytes());
        assertFalse(lfOut.contains("\r"), "an LF file gains no carriage returns");
        assertTrue(lfOut.contains("\n            <bpmn2:extensionElements>\n"));
    }

    @Test
    void declarationWithoutStandaloneStaysWithoutStandalone() throws Exception {
        BpmnDocument doc = BpmnDocument.load(bytes(LF_SOURCE));
        new CommandStack().execute(new SetAttributeCommand(doc, "end", "name", "Done"));
        String out = text(doc.toBytes());
        assertTrue(out.startsWith("<?xml version='1.0' encoding='UTF-8'?>\n"));
        assertFalse(out.contains("standalone"), "standalone must not be added");
    }

    @Test
    void escapedAttributeValuesRoundTrip() throws Exception {
        BpmnDocument doc = BpmnDocument.load(bytes(LF_SOURCE));
        String value = "A < B & \"C\" 'D'\nE\tF";
        new CommandStack().execute(new SetAttributeCommand(doc, "validate", "name", value));

        String out = text(doc.toBytes());
        assertTrue(out.contains("&lt;") && out.contains("&amp;") && out.contains("&quot;"), out);
        assertTrue(out.contains("&#10;") && out.contains("&#9;"), "newline and tab must stay escaped");
        assertTrue(out.contains("'D'"), "apostrophes stay literal inside double quotes");

        BpmnDocument reparsed = BpmnDocument.load(bytes(out));
        assertEquals(value, reparsed.findElementById("validate").getAttribute("name"));
    }

    private static final String UNDO_FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Undo"
                               targetNamespace="http://example.com/undo">
              <bpmn2:process id="Proc_Undo" name="Order" isExecutable="true">
                <bpmn2:startEvent id="Start_Undo"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    /** QA-001 regression: save, then undo, must serialize the undone state, not the saved bytes. */
    @Test
    void undoAfterSaveOfGraphicalEditSerializesTheUndoneState() throws Exception {
        byte[] original = bytes(UNDO_FIXTURE);
        BpmnDocument doc = BpmnDocument.load(original);
        CommandStack stack = new CommandStack();
        stack.execute(new com.bpmnstudio.core.command.ApplyGraphicalSyncCommand(
                doc, UNDO_FIXTURE.replace("name=\"Order\"", "name=\"Edited\"")));
        doc.markSaved(doc.toBytes());
        assertFalse(doc.isDirty());

        stack.undo();
        String out = doc.toXmlString();
        assertTrue(out.contains("name=\"Order\""), out);
        assertFalse(out.contains("Edited"), out);
        assertTrue(doc.isDirty(), "The undone state differs from the saved baseline and must be saved");
    }

    @Test
    void undoAfterSaveOfAttributeEditSerializesTheUndoneState() throws Exception {
        BpmnDocument doc = BpmnDocument.load(bytes(UNDO_FIXTURE));
        CommandStack stack = new CommandStack();
        stack.execute(new SetAttributeCommand(doc, "Proc_Undo", "name", "Edited"));
        doc.markSaved(doc.toBytes());

        stack.undo();
        assertEquals("Order", doc.findElementById("Proc_Undo").getAttribute("name"));
        assertTrue(doc.isDirty());
        assertFalse(text(doc.toBytes()).contains("Edited"));
    }

    /** Edit, then undo without saving: the output must be byte-identical to the file that was opened. */
    @Test
    void undoWithoutSaveRestoresTheOriginalBytesExactly() throws Exception {
        byte[] original = bytes(UNDO_FIXTURE);
        BpmnDocument doc = BpmnDocument.load(original);
        CommandStack stack = new CommandStack();
        stack.execute(new com.bpmnstudio.core.command.ApplyGraphicalSyncCommand(
                doc, UNDO_FIXTURE.replace("name=\"Order\"", "name=\"Edited\"")));
        stack.undo();

        assertFalse(doc.isDirty());
        assertTrue(Arrays.equals(original, doc.toBytes()), "Undo back to the opened state must be byte-identical");
    }
}
