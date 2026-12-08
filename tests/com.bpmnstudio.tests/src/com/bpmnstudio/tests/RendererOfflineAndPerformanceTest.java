package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.renderer.OfflineAssetManager;
import com.bpmnstudio.renderer.RendererSecurityPolicy;

/**
 * Verifies NFR-01 (100-node and 500-node performance budgets),
 * NFR-07 (offline bundled bpmn-js integrity), NFR-08 (browser URL navigation restriction),
 * and NFR-10 (preserved bpmn.io watermark).
 */
public class RendererOfflineAndPerformanceTest {

    @Test
    void offlineBpmnJsBundleExistsAndPreservesWatermark() throws Exception {
        assertTrue(OfflineAssetManager.verifyOfflineBundleIntegrity(),
                "Bundled offline bpmn-js assets must exist, declare CSP, and preserve the bpmn.io watermark (NFR-07, NFR-10)");
    }

    @Test
    void rendererSecurityPolicyBlocksExternalAndTraversalUrls() throws Exception {
        Path root = Files.createTempDirectory("bpmn-security-test-");
        Path inside = root.resolve("index.html");
        RendererSecurityPolicy policy = new RendererSecurityPolicy(root);

        assertTrue(policy.isAllowedLocation("about:blank"));
        assertTrue(policy.isAllowedLocation(inside.toUri().toString()));

        assertFalse(policy.isAllowedLocation("https://example.com/"));
        assertFalse(policy.isAllowedLocation("http://localhost:8080/"));
        assertFalse(policy.isAllowedLocation("javascript:alert(1)"));
        assertFalse(policy.isAllowedLocation(root.getParent().resolve("outside.html").toUri().toString()));
    }

    @Test
    void meetsPerformanceTargetsFor100And500NodeDiagrams() throws Exception {
        String xml100 = generateLinearProcessXml(100);
        long t0 = System.nanoTime();
        BpmnDocument doc100 = BpmnDocument.fromString(xml100);
        long open100Ms = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(open100Ms < 2000, "100-node open took " + open100Ms + "ms (target < 2000ms)");

        String xml500 = generateLinearProcessXml(500);
        long t1 = System.nanoTime();
        BpmnDocument doc500 = BpmnDocument.fromString(xml500);
        long open500Ms = (System.nanoTime() - t1) / 1_000_000;
        assertTrue(open500Ms < 5000, "500-node open took " + open500Ms + "ms (target < 5000ms)");

        // Measure common edit latency (target < 100ms)
        CommandStack stack = new CommandStack();
        long tEdit = System.nanoTime();
        stack.execute(new SetAttributeCommand(doc500, "Task_250", "name", "Updated Node 250"));
        long editMs = (System.nanoTime() - tEdit) / 1_000_000;
        assertTrue(editMs < 100, "Semantic edit on 500-node model took " + editMs + "ms (target < 100ms)");

        // Validate 500-node model has zero errors
        List<ValidationIssue> issues = new CoreBpmnValidator().validate(doc500);
        long errors = issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count();
        assertEquals(0, errors, "500-node synthetic process should have zero semantic errors");

        // Measure save latency (target < 2000ms)
        long tSave = System.nanoTime();
        byte[] saved = doc500.toBytes();
        long saveMs = (System.nanoTime() - tSave) / 1_000_000;
        assertTrue(saved.length > 0);
        assertTrue(saveMs < 2000, "500-node save took " + saveMs + "ms (target < 2000ms)");
    }

    private static String generateLinearProcessXml(int taskCount) {
        StringBuilder sb = new StringBuilder(taskCount * 256);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ")
          .append("xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" ")
          .append("xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" ")
          .append("xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\" id=\"Def_Perf\">\n");
        sb.append("  <bpmn2:process id=\"Proc_Perf\" isExecutable=\"true\">\n");
        sb.append("    <bpmn2:startEvent id=\"Start_1\"/>\n");
        for (int i = 1; i <= taskCount; i++) {
            sb.append("    <bpmn2:task id=\"Task_").append(i).append("\" name=\"Task ").append(i).append("\"/>\n");
        }
        sb.append("    <bpmn2:endEvent id=\"End_1\"/>\n");
        sb.append("    <bpmn2:sequenceFlow id=\"Flow_0\" sourceRef=\"Start_1\" targetRef=\"Task_1\"/>\n");
        for (int i = 1; i < taskCount; i++) {
            sb.append("    <bpmn2:sequenceFlow id=\"Flow_").append(i)
              .append("\" sourceRef=\"Task_").append(i)
              .append("\" targetRef=\"Task_").append(i + 1).append("\"/>\n");
        }
        sb.append("    <bpmn2:sequenceFlow id=\"Flow_").append(taskCount)
          .append("\" sourceRef=\"Task_").append(taskCount).append("\" targetRef=\"End_1\"/>\n");
        sb.append("  </bpmn2:process>\n");
        sb.append("  <bpmndi:BPMNDiagram id=\"Diag_1\"><bpmndi:BPMNPlane id=\"Plane_1\" bpmnElement=\"Proc_Perf\">\n");
        sb.append("    <bpmndi:BPMNShape id=\"S_Start\" bpmnElement=\"Start_1\"><dc:Bounds x=\"50\" y=\"100\" width=\"36\" height=\"36\"/></bpmndi:BPMNShape>\n");
        sb.append("  </bpmndi:BPMNPlane></bpmndi:BPMNDiagram>\n");
        sb.append("</bpmn2:definitions>\n");
        return sb.toString();
    }
}
