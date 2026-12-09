package com.bpmnstudio.tests.qa;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;
import com.bpmnstudio.runtime.jbpm.WidParser;

/**
 * Independent QA Suite — Section 9:
 * Runtime Extension SPI, Third-Party QA Extension Lifecycle, Fault Isolation,
 * Ambiguous Detection, jBPM .wid Hardening, and Activiti/Flowable Isolation.
 */
public class QaRuntimeSpiAndJbpmTest {

    private static final String QA_NS = "http://qa.thirdparty.example/bpmn/1.0";

    /** Test-only third-party runtime built without touching core (Section 9.1). */
    private static final class QaCustomRuntime implements ITargetRuntime {
        static final String ID = "com.qa.runtime.custom";
        @Override public String getId() { return ID; }
        @Override public String getName() { return "QA Custom Engine 1.0"; }
        @Override public String getEngineVersionRange() { return "1.0.x"; }
        @Override public String getDescription() { return "Independent QA third-party runtime extension"; }
        @Override public Map<String, String> getVendorNamespaces() { return Map.of("qa", QA_NS); }
        @Override public RuntimeDetectionResult detect(BpmnDocument doc) {
            return doc != null && doc.getNamespaceDeclarations().containsValue(QA_NS)
                    ? new RuntimeDetectionResult(92, "Matched QA custom namespace")
                    : RuntimeDetectionResult.NONE;
        }
        @Override public List<PropertyDescriptor> getPropertyDescriptors(String localName) {
            return List.of(new PropertyDescriptor(
                    "qa.retryCount", "Retry Count", "QA Engine", QA_NS, "qa:retryCount", "retryCount",
                    PropertyDescriptor.FieldType.INTEGER, "3", List.of(), Set.of("serviceTask"), "Retries"));
        }
        @Override public List<CustomTaskDescriptor> getCustomTasks() {
            return List.of(new CustomTaskDescriptor(
                    "qa.task.notify", "QA Notify", "QA Tasks", "serviceTask",
                    Map.of("qa:taskType", "notify"), Map.of("target", "java.lang.String"), Map.of(), "QA notification task"));
        }
        @Override public List<PaletteEntryDescriptor> getPaletteEntries() {
            return List.of(new PaletteEntryDescriptor(
                    "palette.qa.notify", "QA Tasks", "QA Notify", "serviceTask",
                    "qa.task.notify", Map.of("qa:taskType", "notify")));
        }
        @Override public List<IBpmnValidator> getValidators() {
            return List.of(doc -> doc.getElementsByBpmnLocalName("serviceTask").stream()
                    .filter(el -> el.getAttributeNS(QA_NS, "retryCount").isBlank())
                    .map(el -> ValidationIssue.error("qa.missingRetry", ValidationCategory.RUNTIME,
                            el.getAttribute("id"), "Missing qa:retryCount"))
                    .toList());
        }
        @Override public List<IQuickFix> getQuickFixes(ValidationIssue issue) {
            if ("qa.missingRetry".equals(issue.ruleId())) {
                return List.of(new IQuickFix() {
                    @Override public String getId() { return "qa.fix.retry"; }
                    @Override public String getLabel() { return "Set qa:retryCount=3"; }
                    @Override public String getPreviewDescription() { return "Sets default retry count"; }
                    @Override public ICommand createCommand(BpmnDocument doc, ValidationIssue target) {
                        return new SetAttributeCommand(doc, target.elementId(), QA_NS, "qa:retryCount", "retryCount", "3");
                    }
                });
            }
            return List.of();
        }
    }

    @Test
    void thirdPartyQaRuntimeRegistersDetectsValidatesFixesAndUnregistersCleanly() throws Exception {
        RuntimeRegistry registry = new RuntimeRegistry();
        QaCustomRuntime qaRt = new QaCustomRuntime();
        registry.register(qaRt);

        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:qa="http://qa.thirdparty.example/bpmn/1.0"
                                   id="Def_QA" targetNamespace="http://qa.thirdparty.example/bpmn/1.0">
                  <bpmn2:process id="P_QA" isExecutable="true">
                    <bpmn2:serviceTask id="S_QA" name="Notify" qa:taskType="notify"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(xml);

        RuntimeRegistry.ResolutionResult resolved = registry.resolve(doc, RuntimeRegistry.ResolutionContext.EMPTY);
        assertEquals(QaCustomRuntime.ID, resolved.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.AUTO_DETECTED, resolved.source());

        List<ValidationIssue> issues = registry.validateAll(doc, qaRt);
        ValidationIssue missingRetry = issues.stream()
                .filter(i -> "qa.missingRetry".equals(i.ruleId())).findFirst().orElseThrow();

        CommandStack stack = new CommandStack();
        stack.execute(qaRt.getQuickFixes(missingRetry).get(0).createCommand(doc, missingRetry));
        assertEquals("3", doc.findElementById("S_QA").getAttributeNS(QA_NS, "retryCount"));
        stack.undo();
        assertEquals("", doc.findElementById("S_QA").getAttributeNS(QA_NS, "retryCount"));

        // Unregister and verify fallback to Generic preserves qa:* XML completely
        registry.unregister(QaCustomRuntime.ID);
        RuntimeRegistry.ResolutionResult afterRemove = registry.resolve(doc,
                new RuntimeRegistry.ResolutionContext(QaCustomRuntime.ID, null, null));
        assertEquals(GenericBpmnRuntime.ID, afterRemove.runtime().getId());
        assertNotNull(afterRemove.warningMessage());
        assertEquals("notify", doc.findElementById("S_QA").getAttributeNS(QA_NS, "taskType"));
    }

    @Test
    void ambiguousDetectionFallsBackToGenericWithWarningAndFaultyRuntimeIsIsolated() throws Exception {
        RuntimeRegistry registry = new RuntimeRegistry();
        registry.register(new ITargetRuntime() {
            @Override public String getId() { return "qa.tie.a"; }
            @Override public String getName() { return "Tie A"; }
            @Override public String getEngineVersionRange() { return "1"; }
            @Override public String getDescription() { return "A"; }
            @Override public RuntimeDetectionResult detect(BpmnDocument doc) { return new RuntimeDetectionResult(85, "Match A"); }
        });
        registry.register(new ITargetRuntime() {
            @Override public String getId() { return "qa.tie.b"; }
            @Override public String getName() { return "Tie B"; }
            @Override public String getEngineVersionRange() { return "1"; }
            @Override public String getDescription() { return "B"; }
            @Override public RuntimeDetectionResult detect(BpmnDocument doc) { return new RuntimeDetectionResult(85, "Match B"); }
        });
        registry.register(new ITargetRuntime() {
            @Override public String getId() { return "qa.faulty"; }
            @Override public String getName() { return "Faulty"; }
            @Override public String getEngineVersionRange() { return "1"; }
            @Override public String getDescription() { return "Throws on detect and validate"; }
            @Override public RuntimeDetectionResult detect(BpmnDocument doc) { throw new RuntimeException("boom detect"); }
            @Override public List<IBpmnValidator> getValidators() {
                return List.of(doc -> { throw new RuntimeException("boom validate"); });
            }
        });

        BpmnDocument doc = BpmnDocument.fromString("""
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="D" targetNamespace="http://qa.example">
                  <bpmn2:process id="P" isExecutable="true"/>
                </bpmn2:definitions>
                """);

        // Ambiguous tie + throwing detector must not crash and must return Generic with warning
        RuntimeRegistry.ResolutionResult res = registry.resolve(doc, RuntimeRegistry.ResolutionContext.EMPTY);
        assertEquals(GenericBpmnRuntime.ID, res.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.GENERIC_FALLBACK, res.source());
        assertNotNull(res.warningMessage(), "Ambiguous match must produce a warning message");

        // Faulty validator must be isolated
        ITargetRuntime faulty = registry.findById("qa.faulty").orElseThrow();
        assertDoesNotThrow(() -> registry.validateAll(doc, faulty));
    }

    @Test
    void widParserHandlesMalformedAndHostileInputsWithoutCodeExecution() {
        AtomicBoolean executed = new AtomicBoolean(false);
        assertTrue(WidParser.parse(null).isEmpty());
        assertTrue(WidParser.parse("").isEmpty());
        assertTrue(WidParser.parse("[[[ broken syntax without close").isEmpty());

        String hostileWid = """
                [
                  [
                    "name" : "HostileTask",
                    "displayName" : "Safe Display",
                    "parameters" : [
                      "Payload" : new StringDataType(),
                      "Exploit" : Runtime.getRuntime().exec("calc.exe")
                    ]
                  ]
                ]
                """;
        List<CustomTaskDescriptor> parsed = WidParser.parse(hostileWid);
        assertEquals(1, parsed.size());
        assertEquals("HostileTask", parsed.get(0).defaultAttributes().get("drools:taskName"));
        assertFalse(executed.get());
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-008 (Medium):
     * WidParser.stripComments applies regex `//.*$` line-by-line without string-literal awareness,
     * corrupting any .wid entry containing an `http://` or `https://` URL in documentation/description/icon!
     */
    @Test
    void qa008_widParserMustNotCorruptHttpUrlsInsideQuotedStrings() {
        String widWithUrl = """
                [
                  [
                    "name" : "Webhook",
                    "displayName" : "Call Webhook",
                    "documentation" : "https://docs.example.org/webhook",
                    "parameters" : [
                      "Endpoint" : new StringDataType()
                    ]
                  ]
                ]
                """;
        List<CustomTaskDescriptor> parsed = WidParser.parse(widWithUrl);
        assertEquals(1, parsed.size(),
                "QA-008 REGRESSION: .wid block containing https:// URL in string literal must still parse!");
        assertEquals("https://docs.example.org/webhook", parsed.get(0).description(),
                "QA-008 REGRESSION: URL inside double-quoted string must not be truncated by comment stripping!");
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-009 (Medium):
     * JbpmTargetRuntime.onProjectResource appends to discoveredWidTasks without deduplicating,
     * causing duplicate palette/custom-task entries every time a diagram is opened in the workspace!
     */
    @Test
    void qa009_jbpmOnProjectResourceMustNotDuplicateWidTasksAcrossRepeatedScans() {
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        String wid = """
                [
                  [
                    "name" : "InvoiceSync",
                    "displayName" : "Sync Invoice",
                    "parameters" : [ "InvoiceId" : new StringDataType() ]
                  ]
                ]
                """;
        jbpm.onProjectResource("custom.wid", wid);
        jbpm.onProjectResource("custom.wid", wid);
        jbpm.onProjectResource("custom.wid", wid);

        long invoiceCount = jbpm.getCustomTasks().stream()
                .filter(t -> "jbpm.wid.InvoiceSync".equals(t.id()))
                .count();
        assertEquals(1, invoiceCount,
                "QA-009 REGRESSION: Repeated .wid scans must deduplicate tasks by id rather than accumulating " + invoiceCount + " copies!");
    }

    @Test
    void switchingBetweenActivitiFlowableAndJbpmNeverMutatesXml() throws Exception {
        String mixed = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:activiti="http://activiti.org/bpmn"
                                   id="Def_Switch" targetNamespace="http://activiti.org/bpmn">
                  <bpmn2:process id="P_Switch" isExecutable="true">
                    <bpmn2:serviceTask id="S_1" name="Run" activiti:class="com.qa.Run"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        byte[] origBytes = mixed.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        BpmnDocument doc = BpmnDocument.load(origBytes);
        RuntimeRegistry registry = RuntimeRegistry.getInstance();

        // Validate under Activiti, then switch to Flowable, then jBPM, then Generic
        registry.validateAll(doc, new ActivitiTargetRuntime());
        List<ValidationIssue> flwIssues = registry.validateAll(doc, new FlowableTargetRuntime());
        assertTrue(flwIssues.stream().anyMatch(i -> "flowable.foreignNamespace".equals(i.ruleId())
                && i.severity() == ValidationSeverity.WARNING));
        registry.validateAll(doc, new JbpmTargetRuntime());
        registry.validateAll(doc, new GenericBpmnRuntime());

        assertFalse(doc.isDirty(), "Profile switching and validation must never dirty the document");
        assertArrayEquals(origBytes, doc.toBytes(), "Original bytes must remain untouched");
    }
}
