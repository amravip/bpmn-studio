package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * A .wid resource's custom tasks follow the file: they appear when it is imported, disappear when it is forgotten
 * (deleted, moved away), and a re-import with empty content leaves none of its tasks behind.
 */
public class WidResourceLifecycleTest {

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

    private static final String RES_A = "/Project/a.wid";
    private static final String RES_B = "/Project/b.wid";

    @Test
    void importedResourcesContributeTheirTasksAndForgottenResourcesDoNot() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);

        assertTrue(widTaskIds(jbpm).containsAll(List.of("jbpm.wid.TaskOne", "jbpm.wid.TaskTwo")),
                "Both .wid resources must contribute their tasks");

        jbpm.forgetProjectResource(RES_A);

        List<String> afterForget = widTaskIds(jbpm);
        assertFalse(afterForget.contains("jbpm.wid.TaskOne"), "A forgotten .wid must leave no tasks behind");
        assertTrue(afterForget.contains("jbpm.wid.TaskTwo"), "Forgetting one .wid must keep the other's tasks");
    }

    @Test
    void reimportWithEmptyContentRemovesThatResourcesTasks() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);

        jbpm.onProjectResource(RES_A, "");

        List<String> ids = widTaskIds(jbpm);
        assertFalse(ids.contains("jbpm.wid.TaskOne"), "An emptied .wid must contribute no tasks");
        assertTrue(ids.contains("jbpm.wid.TaskTwo"), "Re-importing one .wid must not touch the other");
    }

    @Test
    void forgettingAnUnknownResourceIsHarmless() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);

        jbpm.forgetProjectResource("/Project/missing.wid");
        jbpm.forgetProjectResource(null);

        assertEquals(List.of("jbpm.wid.TaskOne"), widTaskIds(jbpm));
    }

    private static List<String> widTaskIds(JbpmTargetRuntime jbpm) {
        return jbpm.getCustomTasks().stream()
                .map(CustomTaskDescriptor::id)
                .filter(id -> id.startsWith("jbpm.wid."))
                .toList();
    }
}
