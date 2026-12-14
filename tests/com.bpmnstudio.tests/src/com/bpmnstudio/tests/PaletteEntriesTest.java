package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.renderer.IBpmnRenderer;
import com.bpmnstudio.renderer.RendererPayloads;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * The custom task palette: the JSON the canvas parses must escape everything a runtime may put in a label, and the
 * jBPM palette must show only the tasks of the editor's project.
 */
public class PaletteEntriesTest {

    private static final String WID_A = """
            [
              [
                "name" : "TaskOne",
                "displayName" : "Task One",
                "parameters" : [ "Input" : new StringDataType() ]
              ]
            ]
            """;

    private static final String WID_B = """
            [
              [
                "name" : "TaskTwo",
                "displayName" : "Task Two",
                "parameters" : [ "Input" : new StringDataType() ]
              ]
            ]
            """;

    @Test
    void paletteJsonIsAnArrayOfEntryObjects() {
        List<IBpmnRenderer.PaletteEntry> entries = List.of(
                new IBpmnRenderer.PaletteEntry("palette.a", "Service", "Task One", "task"));

        assertEquals("[{\"id\":\"palette.a\",\"group\":\"Service\",\"label\":\"Task One\",\"bpmnLocalName\":\"task\"}]",
                RendererPayloads.paletteEntriesJson(entries));
        assertEquals("[]", RendererPayloads.paletteEntriesJson(List.of()));
    }

    @Test
    void labelsWithQuotesBackslashesAndControlCharactersAreEscaped() {
        List<IBpmnRenderer.PaletteEntry> entries = List.of(
                new IBpmnRenderer.PaletteEntry("palette.x", "g", "Say \"hi\" \\ now\n\t\u0001", "serviceTask"));

        String json = RendererPayloads.paletteEntriesJson(entries);

        assertTrue(json.contains("\"label\":\"Say \\\"hi\\\" \\\\ now\\n\\t\\u0001\""), json);
        // No raw control characters or unescaped quotes may leak into the JSON text.
        assertFalse(json.contains("\n") || json.contains("\t") || json.contains("\u0001"), json);
    }

    @Test
    void jsonStringEscapesEveryControlCharacter() {
        assertEquals("\"\\u0000\\b\\f\\r\"", RendererPayloads.jsonString("\u0000\b\f\r"));
        assertEquals("null", RendererPayloads.jsonString(null));
    }

    @Test
    void jbpmPaletteShowsOnlyTheEditorsProjectTasks() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource("/ProjectA/src/a.wid", WID_A);
        jbpm.onProjectResource("/ProjectB/src/b.wid", WID_B);

        Set<String> inA = labels(jbpm.getPaletteEntries("/ProjectA/"));
        Set<String> inB = labels(jbpm.getPaletteEntries("/ProjectB/"));

        assertTrue(inA.contains("Task One"), inA.toString());
        assertFalse(inA.contains("Task Two"), inA.toString());
        assertTrue(inB.contains("Task Two"), inB.toString());
        assertFalse(inB.contains("Task One"), inB.toString());
        // The built-in tasks are offered to every project.
        assertTrue(inA.contains("REST Service") && inB.contains("REST Service"), inA + " / " + inB);
    }

    @Test
    void jbpmPaletteEntriesCarryTheTaskDefaults() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource("/ProjectA/src/a.wid", WID_A);

        PaletteEntryDescriptor entry = jbpm.getPaletteEntries("/ProjectA/").stream()
                .filter(e -> "Task One".equals(e.label()))
                .findFirst()
                .orElseThrow();

        assertEquals("jbpm.wid.TaskOne", entry.customTaskId());
        assertEquals("task", entry.bpmnLocalName());
    }

    @Test
    void unscopedPaletteIsTheUnionOfAllProjects() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource("/ProjectA/src/a.wid", WID_A);
        jbpm.onProjectResource("/ProjectB/src/b.wid", WID_B);

        Set<String> all = labels(jbpm.getPaletteEntries());

        assertTrue(all.contains("Task One") && all.contains("Task Two"), all.toString());
    }

    private static Set<String> labels(List<PaletteEntryDescriptor> entries) {
        return entries.stream().map(PaletteEntryDescriptor::label).collect(Collectors.toSet());
    }
}
