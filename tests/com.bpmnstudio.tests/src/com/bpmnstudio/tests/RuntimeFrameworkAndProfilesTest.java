package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.activiti.ActivitiTargetRuntime;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.runtime.flowable.FlowableTargetRuntime;
import com.bpmnstudio.runtime.jbpm.JbpmTargetRuntime;
import com.bpmnstudio.runtime.jbpm.WidParser;
import com.bpmnstudio.runtime.sample.AcmeSampleRuntime;

/**
 * Verifies FR-07, FR-08, FR-09, and Section 6:
 * OSGi extension registry discovery, precedence resolution, graceful missing-runtime fallback,
 * jBPM 7.74.1.Final profile &amp; safe .wid parsing, Flowable/Activiti profiles, and third-party sample runtime.
 */
public class RuntimeFrameworkAndProfilesTest {

    @Test
    void discoversAllInstalledRuntimesViaEclipseExtensionRegistry() {
        RuntimeRegistry registry = RuntimeRegistry.getInstance();
        assertTrue(registry.findById(GenericBpmnRuntime.ID).isPresent(), "Generic profile must be present");
        assertTrue(registry.findById(JbpmTargetRuntime.ID).isPresent(), "jBPM profile must be discovered via OSGi extension point");
        assertTrue(registry.findById(FlowableTargetRuntime.ID).isPresent(), "Flowable profile must be discovered via OSGi extension point");
        assertTrue(registry.findById(ActivitiTargetRuntime.ID).isPresent(), "Activiti profile must be discovered via OSGi extension point");
        assertTrue(registry.findById(AcmeSampleRuntime.ID).isPresent(), "Third-party Acme sample runtime must be discovered without core changes");
    }

    @Test
    void enforcesPrecedenceAndGracefulFallbackWhenRuntimeMissing() throws Exception {
        RuntimeRegistry registry = RuntimeRegistry.getInstance();
        String jbpmXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:drools="http://www.jboss.org/drools"
                                   id="Def_Jbpm">
                  <bpmn2:process id="P_Jbpm" drools:packageName="com.example.jbpm" isExecutable="true"/>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(jbpmXml);

        // 0. Activiti processes saved by the Eclipse BPMN2 Modeler declare the Drools namespace and keep designer
        //    metadata in it; the Activiti wiring decides, not the declaration.
        BpmnDocument modelerActiviti = BpmnDocument.fromString("""
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:activiti="http://activiti.org/bpmn" xmlns:tns="http://www.jboss.org/drools"
                                   xmlns="http://www.jboss.org/drools" id="Def_M" exporter="org.eclipse.bpmn2.modeler.core"
                                   targetNamespace="http://www.jboss.org/drools">
                  <bpmn2:process id="P_M" isExecutable="true">
                    <bpmn2:serviceTask id="S_1" activiti:expression="${svc.run()}">
                      <bpmn2:extensionElements><tns:metaData name="elementname"><tns:metaValue>S</tns:metaValue></tns:metaData>
                      </bpmn2:extensionElements>
                    </bpmn2:serviceTask>
                    <bpmn2:sequenceFlow id="F_1" tns:priority="1" sourceRef="S_1" targetRef="S_1"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """);
        assertEquals("com.bpmnstudio.runtime.activiti",
                registry.resolve(modelerActiviti, RuntimeRegistry.ResolutionContext.EMPTY).runtime().getId());

        // 1. Auto-detect jBPM when no explicit setting
        RuntimeRegistry.ResolutionResult auto = registry.resolve(doc, RuntimeRegistry.ResolutionContext.EMPTY);
        assertEquals(JbpmTargetRuntime.ID, auto.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.AUTO_DETECTED, auto.source());

        // 2. Workspace setting overrides auto-detection
        RuntimeRegistry.ResolutionResult ws = registry.resolve(doc,
                new RuntimeRegistry.ResolutionContext(null, null, FlowableTargetRuntime.ID));
        assertEquals(FlowableTargetRuntime.ID, ws.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.WORKSPACE_SETTING, ws.source());

        // 3. Project overrides workspace; explicit file overrides project
        RuntimeRegistry.ResolutionResult fileOverride = registry.resolve(doc,
                new RuntimeRegistry.ResolutionContext(ActivitiTargetRuntime.ID, FlowableTargetRuntime.ID, GenericBpmnRuntime.ID));
        assertEquals(ActivitiTargetRuntime.ID, fileOverride.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.FILE_OVERRIDE, fileOverride.source());

        // 4. Missing/uninstalled runtime falls back gracefully to Generic with warning and preserves XML
        RuntimeRegistry.ResolutionResult missing = registry.resolve(doc,
                new RuntimeRegistry.ResolutionContext("com.vendor.uninstalled.runtime", null, null));
        assertEquals(GenericBpmnRuntime.ID, missing.runtime().getId());
        assertEquals(RuntimeRegistry.ResolutionSource.GENERIC_FALLBACK, missing.source());
        assertNotNull(missing.warningMessage());
        assertFalse(doc.isDirty(), "Runtime resolution/switching must never mutate XML");
    }

    @Test
    void jbpmWidParserAndValidatorAndQuickFixWorkSafely() throws Exception {
        String sampleWid = """
                import org.jbpm.process.core.datatype.impl.type.StringDataType;
                import org.jbpm.process.core.datatype.impl.type.IntegerDataType;
                [
                  [
                    "name" : "PaymentGateway",
                    "displayName" : "Charge Payment Gateway",
                    "category" : "Finance",
                    "description" : "Calls external payment gateway",
                    "parameters" : [
                      "Amount" : new IntegerDataType(),
                      "Currency" : new StringDataType()
                    ],
                    "results" : [
                      "TransactionId" : new StringDataType()
                    ]
                  ]
                ]
                """;
        List<CustomTaskDescriptor> widTasks = WidParser.parse(sampleWid);
        assertEquals(1, widTasks.size());
        CustomTaskDescriptor payment = widTasks.get(0);
        assertEquals("Charge Payment Gateway", payment.name());
        assertEquals("PaymentGateway", payment.defaultAttributes().get("drools:taskName"));
        assertEquals("java.lang.Integer", payment.inputParameters().get("Amount"));
        assertEquals("java.lang.String", payment.outputParameters().get("TransactionId"));

        // Validate jBPM process missing drools:packageName and businessRuleTask missing ruleFlowGroup
        String jbpmMissingMeta = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:drools="http://www.jboss.org/drools"
                                   id="Def_J">
                  <bpmn2:process id="P_J" isExecutable="true">
                    <bpmn2:businessRuleTask id="Rule_1" name="Score"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(jbpmMissingMeta);
        JbpmTargetRuntime jbpm = new JbpmTargetRuntime();
        List<ValidationIssue> issues = RuntimeRegistry.getInstance().validateAll(doc, jbpm);

        ValidationIssue missingPkg = issues.stream()
                .filter(i -> "jbpm.process.missingPackageName".equals(i.ruleId()))
                .findFirst()
                .orElseThrow();
        assertTrue(issues.stream().anyMatch(i -> "jbpm.businessRuleTask.missingRuleFlowGroup".equals(i.ruleId())));

        // Apply quick fix via CommandStack
        List<IQuickFix> fixes = jbpm.getQuickFixes(missingPkg);
        assertEquals(1, fixes.size());
        CommandStack stack = new CommandStack();
        stack.execute(fixes.get(0).createCommand(doc, missingPkg));
        assertEquals("com.example.process",
                doc.findElementById("P_J").getAttributeNS(JbpmTargetRuntime.NS_DROOLS, "packageName"));
    }

    @Test
    void thirdPartyAcmeSampleRuntimeValidatesWithoutCoreChanges() throws Exception {
        String acmeXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:acme="http://example.org/acme/bpmn/1.0"
                                   id="Def_Acme">
                  <bpmn2:process id="P_Acme" isExecutable="true">
                    <bpmn2:serviceTask id="Audit_1" name="Audit Step" acme:audit="true"/>
                  </bpmn2:process>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(acmeXml);
        RuntimeRegistry registry = RuntimeRegistry.getInstance();
        RuntimeRegistry.ResolutionResult resolved = registry.resolve(doc, RuntimeRegistry.ResolutionContext.EMPTY);
        assertEquals(AcmeSampleRuntime.ID, resolved.runtime().getId());

        ITargetRuntime acme = resolved.runtime();
        assertFalse(acme.getCustomTasks().isEmpty());
        assertFalse(acme.getPaletteEntries().isEmpty());

        List<ValidationIssue> issues = registry.validateAll(doc, acme);
        assertTrue(issues.stream().anyMatch(i -> "acme.audit.missingLevel".equals(i.ruleId())),
                "Third-party runtime validator must flag missing acme:auditLevel");
    }
}
