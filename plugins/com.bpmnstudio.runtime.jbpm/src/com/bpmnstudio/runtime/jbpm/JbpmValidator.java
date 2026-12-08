package com.bpmnstudio.runtime.jbpm;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * jBPM 7.74.1.Final specific BPMN 2.0 runtime validator (FR-09).
 */
public final class JbpmValidator implements IBpmnValidator {

    private static final Set<String> SUPPORTED_SCRIPT_FORMATS = Set.of(
            "http://www.java.com/java",
            "http://www.mvel.org/2.0",
            "http://www.javascript.com/javascript",
            "java",
            "mvel",
            "javascript"
    );

    @Override
    public List<ValidationIssue> validate(BpmnDocument document) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (document == null) {
            return issues;
        }

        // 1. Executable jBPM processes should declare drools:packageName
        for (Element proc : document.getProcesses()) {
            String procId = proc.getAttribute("id");
            String pkg = proc.getAttributeNS(JbpmTargetRuntime.NS_DROOLS, "packageName");
            if (pkg == null || pkg.isBlank()) {
                issues.add(new ValidationIssue(
                        "jbpm.process.missingPackageName",
                        ValidationSeverity.WARNING,
                        ValidationCategory.RUNTIME,
                        procId,
                        "jBPM process '" + procId + "' does not declare drools:packageName (recommended for KIE deployment).",
                        "jbpm.fix.addPackageName"));
            }
        }

        // 2. Business rule tasks in jBPM require drools:ruleFlowGroup
        for (Element brt : document.getElementsByBpmnLocalName("businessRuleTask")) {
            String id = brt.getAttribute("id");
            String group = brt.getAttributeNS(JbpmTargetRuntime.NS_DROOLS, "ruleFlowGroup");
            if (group == null || group.isBlank()) {
                issues.add(ValidationIssue.error(
                        "jbpm.businessRuleTask.missingRuleFlowGroup",
                        ValidationCategory.RUNTIME,
                        id,
                        "jBPM Business Rule Task '" + id + "' requires a drools:ruleFlowGroup attribute."));
            }
        }

        // 3. Script tasks must use a supported jBPM 7.x dialect
        for (Element st : document.getElementsByBpmnLocalName("scriptTask")) {
            String id = st.getAttribute("id");
            String format = st.getAttribute("scriptFormat");
            if (format != null && !format.isBlank() && !SUPPORTED_SCRIPT_FORMATS.contains(format.trim().toLowerCase())
                    && !SUPPORTED_SCRIPT_FORMATS.contains(format.trim())) {
                issues.add(ValidationIssue.warning(
                        "jbpm.scriptTask.unsupportedDialect",
                        ValidationCategory.RUNTIME,
                        id,
                        "Script Task '" + id + "' specifies scriptFormat '" + format
                                + "' which is outside the standard jBPM 7.74 dialects (Java, MVEL, JavaScript)."));
            }
        }

        // 4. User tasks should define a name or TaskName dataInputAssociation
        for (Element ut : document.getElementsByBpmnLocalName("userTask")) {
            String id = ut.getAttribute("id");
            String name = ut.getAttribute("name");
            String taskName = ut.getAttributeNS(JbpmTargetRuntime.NS_DROOLS, "taskName");
            if ((name == null || name.isBlank()) && (taskName == null || taskName.isBlank())) {
                issues.add(ValidationIssue.warning(
                        "jbpm.userTask.missingName",
                        ValidationCategory.RUNTIME,
                        id,
                        "jBPM Human Task '" + id + "' has no name or drools:taskName configured."));
            }
        }

        return issues;
    }
}
