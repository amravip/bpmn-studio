package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Engine-neutral variables that the BPMN document itself declares and that an expression of an element can read:
 * process {@code property} elements, process {@code dataObject} elements, and the input item of a multi-instance
 * activity. Runtimes add their engine variables on top of these (see
 * {@code ITargetRuntime#getExpressionVariables(BpmnDocument, String)}).
 *
 * <p>Read-only: nothing here mutates the document or evaluates an expression.
 */
public final class ExpressionVariables {

    public static final String SOURCE_PROCESS = "Process";
    public static final String SOURCE_DATA = "Data objects";
    public static final String SOURCE_MULTI_INSTANCE = "Multi-instance";

    private static final String MULTI_LOOP = "multiInstanceLoopCharacteristics";

    private ExpressionVariables() {
    }

    /**
     * Variables declared by the document for the element with the given id, in document order. A null or blank id,
     * or an unknown id, yields the empty list. Duplicate names are listed once, the first declaration wins.
     */
    public static List<ExpressionVariable> standard(BpmnDocument doc, String elementId) {
        Objects.requireNonNull(doc, "doc");
        List<ExpressionVariable> out = new ArrayList<>();
        if (elementId == null || elementId.isBlank()) {
            return out;
        }
        Element el = doc.findElementById(elementId);
        if (el == null) {
            return out;
        }
        Element process = enclosingProcess(el);
        if (process != null) {
            for (Element child : BpmnXml.bpmnChildren(process)) {
                String name = child.getAttribute("name").trim();
                if (name.isEmpty()) {
                    name = child.getAttribute("id").trim();
                }
                if (name.isEmpty()) {
                    continue;
                }
                switch (child.getLocalName()) {
                    case "property" -> {
                        String type = ItemDefinitions.structureOf(doc, child.getAttribute("itemSubjectRef"));
                        out.add(new ExpressionVariable(name, type.isEmpty() ? "Process property" : type,
                                "Process property declared by bpmn:property.", SOURCE_PROCESS));
                    }
                    case "dataObject" -> {
                        String type = ProcessVariables.displayType(child.getAttribute("itemSubjectRef"));
                        out.add(new ExpressionVariable(name, type.isEmpty() ? "Data object" : type,
                                "Data object declared in the process.", SOURCE_DATA));
                    }
                    default -> {
                    }
                }
            }
        }
        Element loop = BpmnXml.findChild(el, MULTI_LOOP);
        if (loop != null) {
            for (Element item : BpmnXml.findChildren(loop, "inputDataItem")) {
                String name = item.getAttribute("name").trim();
                if (!name.isEmpty()) {
                    out.add(new ExpressionVariable(name, "Input data item",
                            "Input data item of the multi-instance activity.", SOURCE_MULTI_INSTANCE));
                }
            }
        }
        return distinct(out);
    }

    /** Nearest bpmn:process ancestor (or the element itself), or null. */
    public static Element enclosingProcess(Element el) {
        Node cur = el;
        while (cur instanceof Element e) {
            if ("process".equals(e.getLocalName())) {
                return e;
            }
            cur = e.getParentNode();
        }
        return null;
    }

    /** Keeps the first variable of each name. */
    public static List<ExpressionVariable> distinct(List<ExpressionVariable> vars) {
        Set<String> seen = new HashSet<>();
        List<ExpressionVariable> out = new ArrayList<>();
        for (ExpressionVariable v : vars) {
            if (seen.add(v.name())) {
                out.add(v);
            }
        }
        return List.copyOf(out);
    }
}
