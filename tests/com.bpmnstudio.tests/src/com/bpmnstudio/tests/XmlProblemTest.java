package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.XmlProblem;

/**
 * The recovery mode of the editor reports where a file failed to parse. The line and column come from the parser,
 * and DOCTYPE or size rejections are marked as not repairable so they are never offered for diagram editing.
 */
public class XmlProblemTest {

    /** The end tag on line 4 does not match the open process element. */
    private static final String MISMATCHED = """
            <?xml version="1.0" encoding="UTF-8"?>
            <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL" id="defs">
              <process id="p1">
              </definitions>
            """;

    private static final String WITH_DOCTYPE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE definitions [ <!ENTITY x "y"> ]>
            <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL" id="defs"/>
            """;

    private static XmlProblem problemOf(String xml) {
        try {
            BpmnDocument.load(xml.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return XmlProblem.describe(e);
        }
        throw new AssertionError("expected the document to be rejected");
    }

    @Test
    void mismatchedEndTagReportsItsLineAndColumn() {
        XmlProblem problem = problemOf(MISMATCHED);

        assertEquals(4, problem.line(), problem.toString());
        assertTrue(problem.column() > 0, problem.toString());
        assertTrue(problem.repairable(), "a malformed file can be repaired in the XML Source view");
        assertEquals("line 4, column " + problem.column(), problem.location());
        assertFalse(problem.message().isBlank());
    }

    @Test
    void doctypeIsRejectedAsNotRepairable() {
        XmlProblem problem = problemOf(WITH_DOCTYPE);

        assertFalse(problem.repairable(), problem.toString());
        assertTrue(problem.message().toLowerCase().contains("doctype"), problem.message());
    }

    @Test
    void emptyContentIsRepairableWithoutALocation() {
        XmlProblem problem = problemOf("");

        assertTrue(problem.repairable());
        assertEquals("", problem.location());
        assertEquals(0, problem.line());
    }

    @Test
    void describeWithoutParserCauseKeepsTheMessage() {
        XmlProblem problem = XmlProblem.describe(new java.io.IOException("Document root is not an OMG BPMN 2.0 <definitions> element."));

        assertEquals(0, problem.line());
        assertTrue(problem.repairable());
        assertEquals("Document root is not an OMG BPMN 2.0 <definitions> element.", problem.message());
    }
}
