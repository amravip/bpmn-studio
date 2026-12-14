package com.bpmnstudio.runtime.activitifamily;

import static com.bpmnstudio.runtime.activitifamily.FamilyXml.extChildren;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.qAttr;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.ExpressionVariables;

/**
 * Engine variables that Activiti and Flowable expressions can read, and the condition languages they know.
 * Core variables declared by the document (process properties, data objects, multi-instance input items) are
 * added by the editor and are not repeated here.
 */
final class FamilyExpressions {

    static final String SOURCE_FORM = "Form properties";
    static final String SOURCE_RESULT = "Results";
    static final String SOURCE_START = "Start event";
    static final String SOURCE_TASK = "Task";
    static final String SOURCE_MI = "Multi-instance";
    static final String SOURCE_ENGINE = "Engine";

    private static final List<String> CONDITION_LANGUAGES = List.of("groovy", "javascript", "juel");
    private static final List<String> VARIABLE_HOLDERS = List.of("startEvent", "userTask", "serviceTask", "sendTask",
            "businessRuleTask", "scriptTask", "callActivity", "boundaryEvent", "intermediateCatchEvent");

    private FamilyExpressions() {
    }

    /** Languages offered on Ctrl+Space in the condition language fields. JUEL is the engine default. */
    static List<String> conditionLanguages() {
        return CONDITION_LANGUAGES;
    }

    /** Engine variables for an expression of the element with the given id, in display order. */
    static List<ExpressionVariable> variables(BpmnDocument doc, String elementId, ActivitiDialect d) {
        Element el = doc.findElementById(elementId);
        if (el == null) {
            return List.of();
        }
        List<ExpressionVariable> out = new ArrayList<>();
        Element process = ExpressionVariables.enclosingProcess(el);
        if (process != null) {
            processScope(doc, process, d, out);
        }
        elementScope(el, d, out);
        return ExpressionVariables.distinct(out);
    }

    /** Form properties, result variables and the Flowable task variables of every element of the process. */
    private static void processScope(BpmnDocument doc, Element process, ActivitiDialect d,
                                     List<ExpressionVariable> out) {
        for (String ln : VARIABLE_HOLDERS) {
            for (Element e : doc.getElementsByBpmnLocalName(ln)) {
                if (ExpressionVariables.enclosingProcess(e) != process) {
                    continue;
                }
                String owner = label(e);
                if ("startEvent".equals(ln) || "userTask".equals(ln)) {
                    for (Element f : extChildren(e, d, "formProperty")) {
                        String id = f.getAttribute("id").trim();
                        if (!id.isEmpty()) {
                            out.add(new ExpressionVariable(id, "Form property",
                                    "Form property of " + owner + ".", SOURCE_FORM));
                        }
                    }
                }
                if ("scriptTask".equals(ln)) {
                    addIfSet(out, qAttr(e, d, "resultVariable"), "Result variable",
                            "Receives the result of the script in " + owner + ".", SOURCE_RESULT);
                }
                if (ActivitiFamilySections.SERVICE_LIKE.contains(ln)) {
                    addIfSet(out, qAttr(e, d, "resultVariableName"), "Result variable",
                            "Receives the result of " + owner + ".", SOURCE_RESULT);
                }
                if ("startEvent".equals(ln)) {
                    addIfSet(out, qAttr(e, d, "initiator"), "Initiator variable",
                            "Receives the user who started the process.", SOURCE_START);
                }
                if ("userTask".equals(ln) && d.flowable()) {
                    addIfSet(out, qAttr(e, d, "taskIdVariableName"), "Task id variable",
                            "Receives the id of " + owner + ".", SOURCE_TASK);
                    addIfSet(out, qAttr(e, d, "taskCompleterVariableName"), "Task completer variable",
                            "Receives the user who completed " + owner + ".", SOURCE_TASK);
                }
                if ("callActivity".equals(ln) && d.flowable()) {
                    addIfSet(out, qAttr(e, d, "idVariableName"), "Process instance id variable",
                            "Receives the id of the instance started by " + owner + ".", "Call activity");
                }
                Element errorDef = BpmnXml.findChild(e, "errorEventDefinition");
                if (errorDef != null && d.flowable()) {
                    addIfSet(out, qAttr(errorDef, d, "errorVariableName"), "Error variable",
                            "Receives the error caught by " + owner + ".", "Errors");
                }
            }
        }
    }

    /** Variables that exist only in the scope of this element: multi-instance, execution, task, authenticated user. */
    private static void elementScope(Element el, ActivitiDialect d, List<ExpressionVariable> out) {
        String ln = el.getLocalName();
        Element mi = BpmnXml.findChild(el, "multiInstanceLoopCharacteristics");
        if (mi != null) {
            addIfSet(out, qAttr(mi, d, "elementVariable"), "Element variable",
                    "Current item of the collection.", SOURCE_MI);
            addIfSet(out, qAttr(mi, d, "elementIndexVariable"), "Element index variable",
                    "Zero-based index of the current instance.", SOURCE_MI);
            out.add(builtin(SOURCE_MI, "nrOfInstances", "Number of instances of this activity."));
            out.add(builtin(SOURCE_MI, "nrOfActiveInstances", "Instances that are running now."));
            out.add(builtin(SOURCE_MI, "nrOfCompletedInstances", "Instances that have completed."));
            out.add(builtin(SOURCE_MI, "loopCounter", "Zero-based index of the current instance."));
        }
        if (ActivitiFamilySections.FLOW_NODE_LIKE.contains(ln) || "sequenceFlow".equals(ln)) {
            out.add(builtin(SOURCE_ENGINE, "execution", "The current execution, for example execution.getId()."));
        }
        if ("userTask".equals(ln)) {
            out.add(builtin(SOURCE_TASK, "task", "The current task of a user task, for example task.getName()."));
        }
    }

    private static ExpressionVariable builtin(String source, String name, String description) {
        return new ExpressionVariable(name, "Built-in", description, source);
    }

    private static void addIfSet(List<ExpressionVariable> out, String name, String type, String description,
                                 String source) {
        String v = name == null ? "" : name.trim();
        if (!v.isEmpty()) {
            out.add(new ExpressionVariable(v, type, description, source));
        }
    }

    private static String label(Element e) {
        String name = e.getAttribute("name").trim();
        if (!name.isEmpty()) {
            return name;
        }
        String id = e.getAttribute("id").trim();
        return id.isEmpty() ? e.getLocalName() : id;
    }
}
