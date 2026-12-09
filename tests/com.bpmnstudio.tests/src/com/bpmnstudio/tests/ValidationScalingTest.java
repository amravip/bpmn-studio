package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;

/**
 * Regression guard for QA-015: validation cost must grow linearly with the document, and must not block the UI for
 * seconds on a large process. Each check warms up once, takes the median of several runs, and compares 5,000 nodes
 * with 1,000 nodes. The ratio bound is generous so that slow CI runners do not flake.
 */
public class ValidationScalingTest {

    private static final int SMALL_NODES = 1_000;
    private static final int LARGE_NODES = 5_000;
    private static final int SAMPLES = 5;
    private static final double ABSOLUTE_BOUND_MS = 1_000.0;
    private static final double RATIO_BOUND = 15.0;
    /** Keeps the ratio meaningful when the small run is only a few milliseconds. */
    private static final double RATIO_FLOOR_MS = 5.0;

    @Test
    void coreValidatorScalesLinearlyOnLinearChain() throws IOException {
        assertScalesLinearly("CoreBpmnValidator", false, doc -> new CoreBpmnValidator().validate(doc));
    }

    @Test
    void validateAllWithGenericRuntimeScalesLinearly() throws IOException {
        ITargetRuntime generic = RuntimeRegistry.getInstance().getGenericRuntime();
        assertScalesLinearly("validateAll[generic]", false,
                doc -> RuntimeRegistry.getInstance().validateAll(doc, generic));
    }

    @Test
    void validateAllWithFlowableProfileScalesLinearlyOnFlowableChain() throws IOException {
        ITargetRuntime flowable = new FlowableTargetRuntime();
        assertScalesLinearly("validateAll[flowable]", true,
                doc -> RuntimeRegistry.getInstance().validateAll(doc, flowable));
    }

    private static void assertScalesLinearly(String label, boolean flowable, Consumer<BpmnDocument> validation)
            throws IOException {
        BpmnDocument small = BpmnDocument.load(chainXml(SMALL_NODES, flowable).getBytes(StandardCharsets.UTF_8));
        BpmnDocument large = BpmnDocument.load(chainXml(LARGE_NODES, flowable).getBytes(StandardCharsets.UTF_8));

        // Warm-up: JIT compilation and the one-time XSD compile are not part of the measured cost.
        validation.accept(small);
        validation.accept(large);

        double smallMs = medianMs(() -> validation.accept(small));
        double largeMs = medianMs(() -> validation.accept(large));
        System.out.printf("VALIDATION SCALING %-22s 1,000 nodes: %8.1f ms | 5,000 nodes: %8.1f ms | ratio %.1fx%n",
                label, smallMs, largeMs, largeMs / Math.max(smallMs, RATIO_FLOOR_MS));

        assertTrue(largeMs < ABSOLUTE_BOUND_MS,
                label + ": 5,000-node validation took " + largeMs + " ms, bound is " + ABSOLUTE_BOUND_MS + " ms");
        assertTrue(largeMs < RATIO_BOUND * Math.max(smallMs, RATIO_FLOOR_MS),
                label + ": 5,000 nodes took " + largeMs + " ms vs " + smallMs
                        + " ms for 1,000 nodes; expected linear growth (< " + RATIO_BOUND + "x)");
    }

    private static double medianMs(Runnable action) {
        double[] samples = new double[SAMPLES];
        for (int i = 0; i < SAMPLES; i++) {
            long t0 = System.nanoTime();
            action.run();
            samples[i] = (System.nanoTime() - t0) / 1_000_000.0;
        }
        Arrays.sort(samples);
        return samples[SAMPLES / 2];
    }

    /** A linear chain of service tasks with sequence flows and BPMNDI shapes, optionally Flowable-namespaced. */
    private static String chainXml(int taskCount, boolean flowable) {
        StringBuilder sb = new StringBuilder(taskCount * 256);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ")
          .append("xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" ")
          .append("xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" ")
          .append("xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\" ")
          .append("xmlns:flowable=\"http://flowable.org/bpmn\" ")
          .append("xmlns:qa=\"http://qa.example/perf\" id=\"Def_Scale_").append(taskCount)
          .append("\" targetNamespace=\"http://qa.example/perf\">\n");
        sb.append("  <bpmn2:process id=\"Proc_Scale\" isExecutable=\"true\">\n");
        sb.append("    <bpmn2:startEvent id=\"Start_1\"/>\n");
        for (int i = 1; i <= taskCount; i++) {
            sb.append("    <bpmn2:serviceTask id=\"Task_").append(i).append("\" name=\"Task ").append(i).append("\"");
            if (flowable) {
                sb.append(" flowable:class=\"com.example.scale.Step").append(i).append("\"");
            }
            sb.append(" qa:step=\"").append(i).append("\">")
              .append("<bpmn2:extensionElements><qa:meta key=\"k").append(i).append("\"/></bpmn2:extensionElements>")
              .append("</bpmn2:serviceTask>\n");
        }
        sb.append("    <bpmn2:endEvent id=\"End_1\"/>\n");
        sb.append("    <bpmn2:sequenceFlow id=\"Flow_0\" sourceRef=\"Start_1\" targetRef=\"Task_1\"/>\n");
        for (int i = 1; i < taskCount; i++) {
            sb.append("    <bpmn2:sequenceFlow id=\"Flow_").append(i).append("\" sourceRef=\"Task_").append(i)
              .append("\" targetRef=\"Task_").append(i + 1).append("\"/>\n");
        }
        sb.append("    <bpmn2:sequenceFlow id=\"Flow_").append(taskCount).append("\" sourceRef=\"Task_")
          .append(taskCount).append("\" targetRef=\"End_1\"/>\n");
        sb.append("  </bpmn2:process>\n");
        sb.append("  <bpmndi:BPMNDiagram id=\"Diag_1\"><bpmndi:BPMNPlane id=\"Plane_1\" bpmnElement=\"Proc_Scale\">\n");
        sb.append("    <bpmndi:BPMNShape id=\"S_Start\" bpmnElement=\"Start_1\"><dc:Bounds x=\"50\" y=\"100\" width=\"36\" height=\"36\"/></bpmndi:BPMNShape>\n");
        for (int i = 1; i <= taskCount; i++) {
            int x = 140 + (i - 1) * 140;
            sb.append("    <bpmndi:BPMNShape id=\"S_Task_").append(i).append("\" bpmnElement=\"Task_").append(i)
              .append("\"><dc:Bounds x=\"").append(x).append("\" y=\"78\" width=\"100\" height=\"80\"/></bpmndi:BPMNShape>\n");
        }
        sb.append("    <bpmndi:BPMNShape id=\"S_End\" bpmnElement=\"End_1\"><dc:Bounds x=\"")
          .append(140 + taskCount * 140).append("\" y=\"100\" width=\"36\" height=\"36\"/></bpmndi:BPMNShape>\n");
        sb.append("  </bpmndi:BPMNPlane></bpmndi:BPMNDiagram>\n");
        sb.append("</bpmn2:definitions>\n");
        return sb.toString();
    }
}
