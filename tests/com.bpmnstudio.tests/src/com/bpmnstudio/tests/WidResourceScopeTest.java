package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;

/**
 * Custom tasks from .wid resources are scoped per project: a project's view shows its own resources plus the
 * built-in tasks, forgetting a project's resources leaves other projects untouched, and the unscoped view is unchanged.
 */
public class WidResourceScopeTest {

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

    private static final String SCOPE_A = "/ProjectA/";
    private static final String SCOPE_B = "/ProjectB/";
    private static final String SCOPE_AB = "/ProjectAB/";
    private static final String RES_A = "/ProjectA/src/a.wid";
    private static final String RES_B = "/ProjectB/src/b.wid";
    /** Shares a name prefix with ProjectA but is a different project, so it must not match SCOPE_A. */
    private static final String RES_AB = "/ProjectAB/src/ab.wid";

    private static final Set<String> BUILT_INS = Set.of("jbpm.builtin.Rest", "jbpm.builtin.Email", "jbpm.builtin.Log");

    @Test
    void scopedViewShowsOnlyThatProjectsWidTasksPlusBuiltIns() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);

        Set<String> scopedA = ids(jbpm.getCustomTasks(SCOPE_A));
        Set<String> scopedB = ids(jbpm.getCustomTasks(SCOPE_B));

        assertTrue(scopedA.containsAll(BUILT_INS), scopedA.toString());
        assertTrue(scopedA.contains("jbpm.wid.TaskOne"), scopedA.toString());
        assertFalse(scopedA.contains("jbpm.wid.TaskTwo"), scopedA.toString());
        assertTrue(scopedB.containsAll(BUILT_INS), scopedB.toString());
        assertTrue(scopedB.contains("jbpm.wid.TaskTwo"), scopedB.toString());
        assertFalse(scopedB.contains("jbpm.wid.TaskOne"), scopedB.toString());
    }

    @Test
    void scopedViewMatchesARuntimeThatOnlyEverSawThatProject() {
        JbpmTargetRuntime both = new JbpmTargetRuntime();
        both.onProjectResource(RES_A, WID_A);
        both.onProjectResource(RES_B, WID_B);
        JbpmTargetRuntime onlyA = new JbpmTargetRuntime();
        onlyA.onProjectResource(RES_A, WID_A);

        assertEquals(ids(onlyA.getCustomTasks()), ids(both.getCustomTasks(SCOPE_A)));
    }

    @Test
    void unscopedViewStillListsEveryProjectsTasks() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);

        Set<String> all = ids(jbpm.getCustomTasks());
        assertTrue(all.containsAll(List.of("jbpm.wid.TaskOne", "jbpm.wid.TaskTwo")), all.toString());
        assertEquals(all, ids(jbpm.getCustomTasks(null)));
        assertEquals(all, ids(jbpm.getCustomTasks("  ")));
    }

    @Test
    void forgetProjectResourcesRemovesOnlyThatProjectsResources() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);
        jbpm.onProjectResource(RES_AB, WID_A);

        jbpm.forgetProjectResources(SCOPE_A);

        assertFalse(ids(jbpm.getCustomTasks(SCOPE_A)).contains("jbpm.wid.TaskOne"));
        assertTrue(ids(jbpm.getCustomTasks(SCOPE_B)).contains("jbpm.wid.TaskTwo"));
        // /ProjectAB/ holds the same task id as ProjectA did, so it must survive the forget of /ProjectA/.
        assertTrue(ids(jbpm.getCustomTasks(SCOPE_AB)).contains("jbpm.wid.TaskOne"));
        assertTrue(ids(jbpm.getCustomTasks()).contains("jbpm.wid.TaskOne"));
    }

    @Test
    void forgetProjectResourcesWithNullOrBlankScopeIsNoOp() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        jbpm.onProjectResource(RES_A, WID_A);
        jbpm.onProjectResource(RES_B, WID_B);
        Set<String> before = ids(jbpm.getCustomTasks());

        jbpm.forgetProjectResources(null);
        jbpm.forgetProjectResources("");
        jbpm.forgetProjectResources("   ");

        assertEquals(before, ids(jbpm.getCustomTasks()));
    }

    @Test
    void defaultMethodsOnRuntimeWithoutResourcesBehaveAsDocumented() {
        ITargetRuntime generic = new GenericBpmnRuntime();

        assertEquals(ids(generic.getCustomTasks()), ids(generic.getCustomTasks(SCOPE_A)));
        assertEquals(ids(generic.getCustomTasks()), ids(generic.getCustomTasks(null)));
        assertDoesNotThrow(() -> generic.forgetProjectResources(SCOPE_A));
        assertDoesNotThrow(() -> generic.forgetProjectResources(null));
    }

    private static Set<String> ids(List<CustomTaskDescriptor> tasks) {
        return tasks.stream().map(CustomTaskDescriptor::id).collect(Collectors.toSet());
    }
}
