package com.bpmnstudio.runtime.activitifamily;

import org.w3c.dom.CDATASection;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.DocumentEditCommand;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.IQuickFix;

/**
 * Wraps the condition of a sequence flow in {@code ${...}} in one undoable command. A CDATA condition stays CDATA.
 */
final class WrapConditionFix implements IQuickFix {

    @Override
    public String getId() {
        return "activiti.wrapConditionExpression";
    }

    @Override
    public String getLabel() {
        return "Wrap in ${...}";
    }

    @Override
    public String getPreviewDescription() {
        return "Puts ${ before the condition and } after it, so the engine evaluates it. Nothing inside it changes.";
    }

    @Override
    public ICommand createCommand(BpmnDocument document, ValidationIssue issue) {
        return new DocumentEditCommand(document, getLabel(), defs -> {
            Element flow = issue.elementId() == null ? null : document.findElementById(issue.elementId());
            Element cond = flow == null ? null : BpmnXml.findChild(flow, "conditionExpression");
            if (cond == null) {
                return;
            }
            boolean cdata = false;
            for (Node c = cond.getFirstChild(); c != null; c = c.getNextSibling()) {
                cdata |= c instanceof CDATASection;
            }
            String wrapped = "${" + cond.getTextContent().trim() + "}";
            while (cond.hasChildNodes()) {
                cond.removeChild(cond.getFirstChild());
            }
            cond.appendChild(cdata
                    ? cond.getOwnerDocument().createCDATASection(wrapped)
                    : cond.getOwnerDocument().createTextNode(wrapped));
        });
    }
}
