package com.bpmnstudio.core.command;

import java.util.Objects;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Undoable command for updating a {@code sequenceFlow}'s {@code conditionExpression}
 * with language attribute and CDATA wrapping (FR-05).
 */
public final class SetFlowConditionCommand implements ICommand {

    private final BpmnDocument document;
    private final String flowId;
    private final String expression;
    private final String language;

    private boolean existed;
    private String prevExpression;
    private String prevLanguage;

    public SetFlowConditionCommand(BpmnDocument document, String flowId, String expression, String language) {
        this.document = Objects.requireNonNull(document);
        this.flowId = Objects.requireNonNull(flowId);
        this.expression = expression != null ? expression : "";
        this.language = language;
    }

    @Override
    public String getLabel() {
        return "Update condition on " + flowId;
    }

    @Override
    public void execute() {
        Element flow = document.findElementById(flowId);
        if (flow == null || !"sequenceFlow".equals(flow.getLocalName())) {
            throw new IllegalStateException("SequenceFlow not found: " + flowId);
        }
        Element cond = findCondition(flow);
        existed = cond != null;
        prevExpression = existed ? cond.getTextContent() : null;
        prevLanguage = existed ? cond.getAttribute("language") : null;

        if (expression.isBlank()) {
            if (cond != null) {
                flow.removeChild(cond);
            }
        } else {
            if (cond == null) {
                Document dom = document.getDom();
                String prefix = flow.getPrefix();
                String qName = (prefix != null && !prefix.isBlank()) ? prefix + ":conditionExpression" : "conditionExpression";
                cond = dom.createElementNS(BpmnNamespaces.BPMN2, qName);
                String xsiPrefix = ensureXsiPrefix(document.getDefinitionsElement());
                String bpmnPrefix = (prefix != null && !prefix.isBlank()) ? prefix + ":" : "";
                cond.setAttributeNS(BpmnNamespaces.XSI, xsiPrefix + ":type", bpmnPrefix + "tFormalExpression");
                flow.appendChild(cond);
            }
            if (language != null && !language.isBlank()) {
                cond.setAttribute("language", language);
            } else {
                cond.removeAttribute("language");
            }
            while (cond.hasChildNodes()) {
                cond.removeChild(cond.getFirstChild());
            }
            cond.appendChild(document.getDom().createCDATASection(expression));
        }
        document.markDirty();
    }

    @Override
    public void undo() {
        Element flow = document.findElementById(flowId);
        if (flow == null) {
            return;
        }
        Element cond = findCondition(flow);
        if (!existed) {
            if (cond != null) {
                flow.removeChild(cond);
            }
        } else {
            if (cond == null) {
                Document dom = document.getDom();
                String prefix = flow.getPrefix();
                String qName = (prefix != null && !prefix.isBlank()) ? prefix + ":conditionExpression" : "conditionExpression";
                cond = dom.createElementNS(BpmnNamespaces.BPMN2, qName);
                flow.appendChild(cond);
            }
            if (prevLanguage != null && !prevLanguage.isBlank()) {
                cond.setAttribute("language", prevLanguage);
            } else {
                cond.removeAttribute("language");
            }
            while (cond.hasChildNodes()) {
                cond.removeChild(cond.getFirstChild());
            }
            cond.appendChild(document.getDom().createCDATASection(prevExpression != null ? prevExpression : ""));
        }
        document.refreshDirtyState();
    }

    private static Element findCondition(Element flow) {
        Node c = flow.getFirstChild();
        while (c != null) {
            if (c.getNodeType() == Node.ELEMENT_NODE
                    && "conditionExpression".equals(c.getLocalName())
                    && BpmnNamespaces.BPMN2.equals(c.getNamespaceURI())) {
                return (Element) c;
            }
            c = c.getNextSibling();
        }
        return null;
    }

    private static String ensureXsiPrefix(Element root) {
        if (!root.hasAttribute("xmlns:xsi")) {
            root.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:xsi", BpmnNamespaces.XSI);
        }
        return "xsi";
    }
}
