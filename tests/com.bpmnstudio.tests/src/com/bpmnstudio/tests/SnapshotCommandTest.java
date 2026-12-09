package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.SnapshotCommand;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Verifies the snapshot-based undoable command used by layout repair and XML Source apply.
 */
public class SnapshotCommandTest {

    private static final String FIXTURE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_Snap"
                               targetNamespace="http://example.com/snap">
              <bpmn2:process id="Proc_Snap" name="Before" isExecutable="true">
                <bpmn2:startEvent id="Start_Snap"/>
              </bpmn2:process>
            </bpmn2:definitions>
            """;

    private static void rename(BpmnDocument doc, String name) {
        doc.findElementById("Proc_Snap").setAttribute("name", name);
        doc.markDirty();
    }

    @Test
    void executeUndoAndRedoRestoreTheRecordedStates() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(new SnapshotCommand("Rename", doc, () -> rename(doc, "After")));
        assertEquals("After", doc.findElementById("Proc_Snap").getAttribute("name"));

        stack.undo();
        assertEquals("Before", doc.findElementById("Proc_Snap").getAttribute("name"));
        assertFalse(doc.isDirty(), "Undo back to the opened state must not leave the document dirty");

        // CommandStack.redo() calls execute() again; that must replay the recorded result, not run the mutation twice.
        int[] runs = {0};
        SnapshotCommand counted = new SnapshotCommand("Rename", doc, () -> {
            runs[0]++;
            rename(doc, "After");
        });
        stack.execute(counted);
        stack.undo();
        stack.redo();
        assertEquals(1, runs[0]);
        assertEquals("After", doc.findElementById("Proc_Snap").getAttribute("name"));
    }

    @Test
    void failingMutationRestoresTheBeforeStateAndRethrows() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        assertThrows(IllegalStateException.class, () -> stack.execute(new SnapshotCommand("Broken", doc, () -> {
            rename(doc, "Half Mutated");
            throw new java.io.IOException("source rejected");
        })));
        assertEquals("Before", doc.findElementById("Proc_Snap").getAttribute("name"));
        assertFalse(stack.canUndo(), "A failed command must not be recorded in the history");
    }

    @Test
    void saveThenUndoSerializesTheUndoneState() throws Exception {
        BpmnDocument doc = BpmnDocument.fromString(FIXTURE);
        CommandStack stack = new CommandStack();
        stack.execute(new SnapshotCommand("Rename", doc, () -> rename(doc, "After")));
        doc.markSaved(doc.toBytes());

        stack.undo();
        String xml = doc.toXmlString();
        assertTrue(xml.contains("name=\"Before\""), xml);
        assertFalse(xml.contains("name=\"After\""), xml);
        assertTrue(doc.isDirty());
    }
}
