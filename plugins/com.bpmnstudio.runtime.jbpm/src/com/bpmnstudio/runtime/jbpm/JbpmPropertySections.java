package com.bpmnstudio.runtime.jbpm;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataSections;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.PropertySection;

/**
 * jBPM property sections: process variables on the process, and the Data inputs and Data outputs tables on the
 * activities that jBPM runs as work items or human tasks.
 */
final class JbpmPropertySections {

    /** Activities that accept ioSpecification parameters in jBPM (work items and human tasks). */
    static final Set<String> MAPPED_ACTIVITIES = Set.of("task", "serviceTask", "userTask", "sendTask", "receiveTask",
            "businessRuleTask", "callActivity");

    private static final String CALL_INPUTS = "Values passed from this process into the called process. Each row names"
            + " a variable of the called process and gives the value: a variable of this process or a constant."
            + " Example: the input `childAmount` taken from the process variable `amount`.";
    private static final String CALL_OUTPUTS = "Values copied back from the called process when it completes. Each row"
            + " names a variable of the called process and the variable of this process that receives it. Example: the"
            + " output `childResult` written to the process variable `total`.";

    private static final String WORK_ITEM_INPUTS = "Parameters that jBPM passes to the work item handler when the task"
            + " starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount`"
            + " mapped to the process variable `amount`.";
    private static final String USER_TASK_INPUTS = "Inputs of the human task. jBPM reads TaskName, ActorId, GroupId,"
            + " Priority, Comment, Skippable and similar names as task properties; any other name is passed as an"
            + " ordinary parameter. Example: `TaskName` with the constant `ManagerReview`.";
    private static final String OUTPUTS = "Results that the task returns when it completes. Each row names a result and"
            + " the process variable that receives it. Example: the result `Result` written to the process variable"
            + " `status`.";

    private JbpmPropertySections() {
    }

    static List<PropertySection> build(BpmnDocument doc, String elementId) {
        Element el = elementId == null || elementId.isBlank() ? null : doc.findElementById(elementId);
        List<PropertySection> out = new ArrayList<>();
        if (el == null) {
            return out;
        }
        if ("process".equals(el.getLocalName())) {
            add(out, DataSections.processVariables(doc, elementId, "jbpm.processVariables", "Process variables",
                    ProcessVariables.Style.PROPERTY, null, null));
        } else if (MAPPED_ACTIVITIES.contains(el.getLocalName())) {
            String local = el.getLocalName();
            boolean call = "callActivity".equals(local);
            String inputs = call ? CALL_INPUTS : "userTask".equals(local) ? USER_TASK_INPUTS : WORK_ITEM_INPUTS;
            String outputs = call ? CALL_OUTPUTS : OUTPUTS;
            add(out, DataSections.dataInputs(doc, elementId, "jbpm.dataInputs", "Data inputs", inputs,
                    JbpmDataTypes.INSTANCE));
            add(out, DataSections.dataOutputs(doc, elementId, "jbpm.dataOutputs", "Data outputs", outputs,
                    JbpmDataTypes.INSTANCE));
        }
        return out;
    }

    private static void add(List<PropertySection> out, PropertySection section) {
        if (section != null) {
            out.add(section);
        }
    }
}
