package com.bpmnstudio.runtime.jbpm;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataMappings;
import com.bpmnstudio.core.properties.ExpressionVariables;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.ProcessVariables.Style;
import com.bpmnstudio.core.properties.ProcessVariables.Variable;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.IQuickFix;

/** jBPM quick fixes. */
final class JbpmQuickFixes {

    /** The core rule for a data association that refers to a missing element or variable. */
    static final String DANGLING_RULE = "core.dataAssociation.danglingReference";
    static final String FIX_ID = "jbpm.fix.declareVariable";

    /**
     * The variable side of a data association: the sourceRef of a data input association or the targetRef of a data
     * output association. The core message carries the role, so the quick fix works from a marker too.
     */
    private static final Pattern VARIABLE_REFERENCE = Pattern.compile(
            "refers to '([^']+)' in (dataInputAssociation sourceRef|dataOutputAssociation targetRef),");

    private JbpmQuickFixes() {
    }

    /**
     * Quick fixes for one issue. Only a dangling variable reference of a data association is offered; an element
     * reference (for example the targetRef of a data input association) gets no fix.
     */
    static List<IQuickFix> forIssue(ValidationIssue issue) {
        if (issue == null || issue.elementId() == null || !DANGLING_RULE.equals(issue.ruleId())) {
            return List.of();
        }
        String name = variableName(issue.message());
        return name == null ? List.of() : List.of(declareVariable(name));
    }

    /** The dangling variable named by a core message, or null when the reference is not a variable side. */
    static String variableName(String message) {
        if (message == null) {
            return null;
        }
        Matcher m = VARIABLE_REFERENCE.matcher(message);
        return m.find() ? m.group(1) : null;
    }

    private static IQuickFix declareVariable(String name) {
        return new IQuickFix() {
            @Override
            public String getId() {
                return FIX_ID;
            }

            @Override
            public String getLabel() {
                return "Declare process variable '" + name + "'";
            }

            @Override
            public String getPreviewDescription() {
                return "Adds the process property '" + name + "' to the process, typed from the data element that uses"
                        + " it when possible. One undo step.";
            }

            @Override
            public ICommand createCommand(BpmnDocument document, ValidationIssue issue) {
                return declare(document, issue.elementId(), name);
            }
        };
    }

    /** Declares the variable on the process of the activity, keeping the existing variables. */
    static ICommand declare(BpmnDocument document, String activityId, String name) {
        Element activity = document.findElementById(activityId);
        Element process = activity == null ? null : ExpressionVariables.enclosingProcess(activity);
        if (process == null) {
            throw new IllegalStateException("The data mapping of '" + activityId + "' is not in a process.");
        }
        String processId = process.getAttribute("id");
        if (ProcessVariables.idFor(process, name) != null) {
            throw new IllegalStateException("Process variable '" + name + "' is already declared.");
        }
        List<Variable> vars = new ArrayList<>(ProcessVariables.read(document, processId, Style.PROPERTY, null));
        vars.add(new Variable(name, typeOf(document, activityId, name), "", -1));
        return ProcessVariables.write(document, processId, Style.PROPERTY, null, null, vars);
    }

    /** Type of the data element that maps the variable, or "" when none does. */
    private static String typeOf(BpmnDocument document, String activityId, String name) {
        for (DataMappings.Input in : DataMappings.inputs(document, activityId, JbpmDataTypes.INSTANCE)) {
            if (name.equals(in.variable()) && !in.type().isBlank()) {
                return in.type();
            }
        }
        for (DataMappings.Output out : DataMappings.outputs(document, activityId, JbpmDataTypes.INSTANCE)) {
            if (name.equals(out.variable()) && !out.type().isBlank()) {
                return out.type();
            }
        }
        return "";
    }
}
