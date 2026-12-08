package com.bpmnstudio.engine.compat;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.activiti.bpmn.converter.BpmnXMLConverter;
import org.activiti.bpmn.model.BpmnModel;
import org.activiti.bpmn.model.EndEvent;
import org.activiti.bpmn.model.MultiInstanceLoopCharacteristics;
import org.activiti.bpmn.model.Process;
import org.activiti.bpmn.model.SequenceFlow;
import org.activiti.bpmn.model.StartEvent;
import org.activiti.bpmn.model.UserTask;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;

/**
 * Investigates the Activiti 9.0.0 converter truncating a process after a user task that carries
 * multiInstanceLoopCharacteristics. Informational: prints the number of flow elements each variant parses to,
 * and never fails. The assertions that record the failure live in {@link ActivitiConverterCompatTest}.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ActivitiTruncationProbeTest {

    private static final String ENGINE = "activiti";
    private static final String V = Versions.ACTIVITI;

    private static String saved;
    private static String multi1;
    private static String mi;

    @BeforeAll
    static void load() throws Exception {
        // The editor's quick fix puts a line break before the end tag; undo it here to probe the compact layout.
        saved = EditedBpmn.build(new ActivitiTargetRuntime(), false).replaceAll(
                "(</bpmn2:multiInstanceLoopCharacteristics>)\\s+(</bpmn2:userTask>)", "$1$2");
        Matcher m = Pattern.compile("<bpmn2:userTask id=\"Multi_1\".*?</bpmn2:userTask>").matcher(saved);
        assertTrue(m.find(), "Multi_1 user task not found in the saved XML");
        multi1 = m.group();
        mi = multi1.substring(multi1.indexOf("<bpmn2:multiInstanceLoopCharacteristics"),
                multi1.indexOf("</bpmn2:multiInstanceLoopCharacteristics>") + "</bpmn2:multiInstanceLoopCharacteristics>".length());
    }

    private static int flowElements(byte[] bytes) {
        return new BpmnXMLConverter().convertToBpmnModel(() -> new ByteArrayInputStream(bytes), false, false)
                .getMainProcess().getFlowElements().size();
    }

    private static void report(String variant, String xml) {
        int n = flowElements(xml.getBytes(StandardCharsets.UTF_8));
        System.out.println("[truncation] activiti " + V + " / " + variant + ": " + n + " flow elements (full = 20)");
    }

    /** (a) a model built in code, written by Activiti's own converter, then re-parsed by the same engine. */
    @Test
    void inCodeModelWrittenByTheEngineItself() {
        BpmnModel model = new BpmnModel();
        Process p = new Process();
        p.setId("P");
        StartEvent s = new StartEvent();
        s.setId("S");
        UserTask u = new UserTask();
        u.setId("U");
        MultiInstanceLoopCharacteristics loop = new MultiInstanceLoopCharacteristics();
        loop.setSequential(false);
        loop.setLoopCardinality("3");
        u.setLoopCharacteristics(loop);
        EndEvent e = new EndEvent();
        e.setId("E");
        SequenceFlow f1 = new SequenceFlow("S", "U");
        f1.setId("F1");
        SequenceFlow f2 = new SequenceFlow("U", "E");
        f2.setId("F2");
        p.addFlowElement(s);
        p.addFlowElement(u);
        p.addFlowElement(e);
        p.addFlowElement(f1);
        p.addFlowElement(f2);
        model.addProcess(p);
        byte[] written = new BpmnXMLConverter().convertToXML(model);
        System.out.println("[truncation] activiti " + V + " / in-code model, engine-written XML: "
                + new String(written, StandardCharsets.UTF_8).replace('\n', ' ').replaceAll("\\s+", " "));
        System.out.println("[truncation] activiti " + V + " / in-code model re-parsed: " + flowElements(written)
                + " flow elements (full = 5)");
    }

    /** (b) position of the multi-instance element inside the user task. */
    @Test
    void multiInstancePositionInsideTheUserTask() {
        String incoming = "<bpmn2:incoming>Flow_7</bpmn2:incoming><bpmn2:outgoing>Flow_8</bpmn2:outgoing>";
        String first = "<bpmn2:userTask id=\"Multi_1\" name=\"Review all\">" + mi + incoming + "</bpmn2:userTask>";
        String last = "<bpmn2:userTask id=\"Multi_1\" name=\"Review all\">" + incoming + mi + "</bpmn2:userTask>";
        report("(b) multiInstance as the first child", saved.replace(multi1, first));
        report("(b) multiInstance as the last child (as saved)", saved.replace(multi1, last));
    }

    /**
     * (f) the saved XML with only whitespace added between the loop end tag and the task end tag. Activiti's
     * MultiInstanceParser advances one event past the loop end tag; a whitespace text node absorbs that step, a
     * bare end tag does not.
     */
    @Test
    void whitespaceBetweenTheLoopAndTheTaskEndTag() {
        String closing = "</bpmn2:multiInstanceLoopCharacteristics></bpmn2:userTask>";
        report("(f) saved XML plus a newline before the task end tag",
                saved.replace(closing, "</bpmn2:multiInstanceLoopCharacteristics>\n</bpmn2:userTask>"));
    }

    /** (c) the same element on a service task instead of a user task. */
    @Test
    void multiInstanceOnAServiceTask() {
        report("(c) multiInstance on a serviceTask", saved.replace(multi1, multi1.replace("userTask", "serviceTask")));
    }

    /** (d) extensionElements present on the task, before and after the multi-instance element. */
    @Test
    void extensionElementsAroundTheMultiInstanceElement() {
        String emptyExt = "<bpmn2:extensionElements/>";
        String withChild = "<bpmn2:extensionElements><activiti:taskListener event=\"create\" class=\"com.acme.X\"/></bpmn2:extensionElements>";
        String head = "<bpmn2:userTask id=\"Multi_1\" name=\"Review all\"><bpmn2:incoming>Flow_7</bpmn2:incoming><bpmn2:outgoing>Flow_8</bpmn2:outgoing>";
        report("(d) empty extensionElements before the multiInstance element",
                saved.replace(multi1, head.replace("<bpmn2:incoming>", emptyExt + "<bpmn2:incoming>") + mi + "</bpmn2:userTask>"));
        report("(d) extensionElements with a taskListener after the multiInstance element",
                saved.replace(multi1, head + mi + withChild + "</bpmn2:userTask>"));
    }

    /** (e) the loop element without any Activiti attributes or children, and the saved form for comparison. */
    @Test
    void minimalLoopElementVariants() {
        String head = "<bpmn2:userTask id=\"Multi_1\" name=\"Review all\"><bpmn2:incoming>Flow_7</bpmn2:incoming><bpmn2:outgoing>Flow_8</bpmn2:outgoing>";
        report("(e) bare loop element (no attributes)",
                saved.replace(multi1, head + "<bpmn2:multiInstanceLoopCharacteristics/></bpmn2:userTask>"));
        report("(e) loop with cardinality only",
                saved.replace(multi1, head + "<bpmn2:multiInstanceLoopCharacteristics isSequential=\"false\"><bpmn2:loopCardinality>3</bpmn2:loopCardinality></bpmn2:multiInstanceLoopCharacteristics></bpmn2:userTask>"));
        report("(e) user task with no loop element", saved.replace(multi1, head + "</bpmn2:userTask>"));
    }
}
