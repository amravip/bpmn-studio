package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Namespace-aware DOM helpers for BPMN children. Child insertion follows the sequence order of
 * {@code Semantic.xsd} for the owner's type; non-BPMN children are never moved or used as anchors.
 *
 * <p>Ordering tables were derived from the complexType extension chains in {@code Semantic.xsd}
 * (tBaseElement -> tFlowElement -> tFlowNode -> tActivity -> tTask / tSubProcess, tCatchEvent,
 * tThrowEvent, and the loop and event-definition types). Each entry is one slot; {@code a|b}
 * marks an XSD choice whose members share a slot.
 */
public final class BpmnXml {

    public static final Set<String> GATEWAY_TYPES = Set.of(
            "exclusiveGateway", "inclusiveGateway", "parallelGateway", "eventBasedGateway", "complexGateway");
    public static final Set<String> DEFAULT_GATEWAY_TYPES = Set.of(
            "exclusiveGateway", "inclusiveGateway", "complexGateway");
    public static final Set<String> CATCH_EVENT_TYPES = Set.of(
            "startEvent", "intermediateCatchEvent", "boundaryEvent");
    public static final Set<String> THROW_EVENT_TYPES = Set.of(
            "endEvent", "intermediateThrowEvent");
    public static final Set<String> ACTIVITY_TYPES = Set.of(
            "task", "serviceTask", "sendTask", "receiveTask", "userTask", "manualTask", "businessRuleTask",
            "scriptTask", "callActivity", "subProcess", "transaction", "adHocSubProcess");

    private static final String XSI_TYPE = "type";
    private static final String FORMAL_EXPRESSION = "tFormalExpression";

    private static final List<String> BASE = List.of("documentation", "extensionElements");
    private static final List<String> FLOW_ELEMENT = seq(BASE, "auditing", "monitoring", "categoryValueRef");
    private static final List<String> FLOW_NODE = seq(FLOW_ELEMENT, "incoming", "outgoing");
    private static final List<String> ACTIVITY = seq(FLOW_NODE, "ioSpecification", "property",
            "dataInputAssociation", "dataOutputAssociation", "resourceRole", "loopCharacteristics");
    private static final List<String> SUBPROCESS = seq(ACTIVITY, "laneSet", "flowElement", "artifact");
    private static final List<String> CATCH_EVENT = seq(FLOW_NODE, "property", "dataOutput",
            "dataOutputAssociation", "outputSet", "eventDefinition", "eventDefinitionRef");
    private static final List<String> THROW_EVENT = seq(FLOW_NODE, "property", "dataInput",
            "dataInputAssociation", "inputSet", "eventDefinition", "eventDefinitionRef");

    private static final List<String> IO_SPECIFICATION = seq(BASE, "dataInput", "dataOutput", "inputSet", "outputSet");
    private static final List<String> DATA_ASSOCIATION = seq(BASE, "sourceRef", "targetRef", "transformation",
            "assignment");

    private static final Map<String, List<String>> ORDER = Map.ofEntries(
            Map.entry("process", seq(BASE, "supportedInterfaceRef", "ioSpecification", "ioBinding", "auditing",
                    "monitoring", "property", "laneSet", "flowElement", "artifact", "resourceRole",
                    "correlationSubscription", "supports")),
            Map.entry("ioSpecification", IO_SPECIFICATION),
            Map.entry("inputSet", seq(BASE, "dataInputRefs", "optionalInputRefs", "whileExecutingInputRefs",
                    "outputSetRefs")),
            Map.entry("outputSet", seq(BASE, "dataOutputRefs", "optionalOutputRefs", "whileExecutingOutputRefs",
                    "inputSetRefs")),
            Map.entry("dataInputAssociation", DATA_ASSOCIATION),
            Map.entry("dataOutputAssociation", DATA_ASSOCIATION),
            Map.entry("assignment", seq(BASE, "from", "to")),
            Map.entry("sequenceFlow", seq(FLOW_ELEMENT, "conditionExpression")),
            Map.entry("exclusiveGateway", FLOW_NODE),
            Map.entry("inclusiveGateway", FLOW_NODE),
            Map.entry("parallelGateway", FLOW_NODE),
            Map.entry("eventBasedGateway", FLOW_NODE),
            Map.entry("complexGateway", seq(FLOW_NODE, "activationCondition")),
            Map.entry("startEvent", CATCH_EVENT),
            Map.entry("intermediateCatchEvent", CATCH_EVENT),
            Map.entry("boundaryEvent", CATCH_EVENT),
            Map.entry("endEvent", THROW_EVENT),
            Map.entry("intermediateThrowEvent", THROW_EVENT),
            Map.entry("task", ACTIVITY),
            Map.entry("serviceTask", ACTIVITY),
            Map.entry("sendTask", ACTIVITY),
            Map.entry("receiveTask", ACTIVITY),
            Map.entry("manualTask", ACTIVITY),
            Map.entry("businessRuleTask", ACTIVITY),
            Map.entry("callActivity", ACTIVITY),
            Map.entry("userTask", seq(ACTIVITY, "rendering")),
            Map.entry("scriptTask", seq(ACTIVITY, "script")),
            Map.entry("subProcess", SUBPROCESS),
            Map.entry("transaction", SUBPROCESS),
            Map.entry("adHocSubProcess", seq(SUBPROCESS, "completionCondition")),
            Map.entry("timerEventDefinition", seq(BASE, "timeDate|timeDuration|timeCycle")),
            Map.entry("conditionalEventDefinition", seq(BASE, "condition")),
            Map.entry("messageEventDefinition", seq(BASE, "operationRef")),
            Map.entry("linkEventDefinition", seq(BASE, "source", "target")),
            Map.entry("signalEventDefinition", BASE),
            Map.entry("errorEventDefinition", BASE),
            Map.entry("escalationEventDefinition", BASE),
            Map.entry("compensateEventDefinition", BASE),
            Map.entry("cancelEventDefinition", BASE),
            Map.entry("terminateEventDefinition", BASE),
            Map.entry("standardLoopCharacteristics", seq(BASE, "loopCondition")),
            Map.entry("multiInstanceLoopCharacteristics", seq(BASE, "loopCardinality", "loopDataInputRef",
                    "loopDataOutputRef", "inputDataItem", "outputDataItem", "complexBehaviorDefinition",
                    "completionCondition")));

    /** Flow element names that stand for the abstract {@code flowElement} slot inside sub-processes. */
    private static final Set<String> FLOW_ELEMENT_NAMES = Set.of(
            "task", "serviceTask", "sendTask", "receiveTask", "userTask", "manualTask", "businessRuleTask",
            "scriptTask", "callActivity", "subProcess", "transaction", "adHocSubProcess",
            "startEvent", "endEvent", "intermediateCatchEvent", "intermediateThrowEvent", "boundaryEvent",
            "exclusiveGateway", "inclusiveGateway", "parallelGateway", "eventBasedGateway", "complexGateway",
            "sequenceFlow", "dataObject", "dataObjectReference", "dataStoreReference");
    private static final Set<String> ARTIFACT_NAMES = Set.of("textAnnotation", "association", "group");

    private BpmnXml() {
    }

    // ---------------------------------------------------------------- lookup

    /** Direct children in the BPMN 2.0 namespace, in document order. */
    public static List<Element> bpmnChildren(Element owner) {
        List<Element> out = new ArrayList<>();
        for (Node n = owner.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE && BpmnNamespaces.BPMN2.equals(n.getNamespaceURI())) {
                out.add((Element) n);
            }
        }
        return out;
    }

    public static Element findChild(Element owner, String localName) {
        if (owner == null) {
            return null;
        }
        for (Element c : bpmnChildren(owner)) {
            if (localName.equals(c.getLocalName())) {
                return c;
            }
        }
        return null;
    }

    public static List<Element> findChildren(Element owner, String localName) {
        List<Element> out = new ArrayList<>();
        for (Element c : bpmnChildren(owner)) {
            if (localName.equals(c.getLocalName())) {
                out.add(c);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- mutation

    /** Removes every direct BPMN child with the given local name. Returns true if any was removed. */
    public static boolean removeChildren(Element owner, String localName) {
        boolean any = false;
        for (Element c : findChildren(owner, localName)) {
            owner.removeChild(c);
            any = true;
        }
        return any;
    }

    /**
     * Returns the existing direct child, or creates one with the owner's prefix and inserts it at the
     * XSD sequence position (before the first BPMN child that must come later; appended otherwise).
     */
    public static Element ensureChild(Element owner, String localName) {
        Element existing = findChild(owner, localName);
        if (existing != null) {
            return existing;
        }
        return createChild(owner, localName);
    }

    /**
     * Always creates a new BPMN child with the owner's prefix and inserts it at its XSD sequence position,
     * after any existing child of the same slot. Use it for repeatable children such as {@code dataInput}
     * or {@code dataInputAssociation}; use {@link #ensureChild} for singleton children.
     */
    public static Element createChild(Element owner, String localName) {
        Document doc = owner.getOwnerDocument();
        Element child = doc.createElementNS(BpmnNamespaces.BPMN2, qualify(owner, localName));
        List<String> order = ORDER.get(owner.getLocalName());
        Node anchor = null;
        if (order != null) {
            int target = rank(order, localName);
            for (Element c : bpmnChildren(owner)) {
                if (rank(order, c.getLocalName()) > target) {
                    anchor = c;
                    break;
                }
            }
        }
        insertFormatted(owner, child, anchor);
        return child;
    }

    /**
     * Inserts {@code child} before {@code anchor} (or at the end when {@code anchor} is null) with the
     * indentation of the surrounding source. When the owner is written on its own line, the child gets a
     * newline and the sibling indentation in front of it, and the owner's closing tag stays on its own line.
     * A compact owner (children on the same line as its tags) receives the child without whitespace.
     */
    public static void insertFormatted(Element owner, Node child, Node anchor) {
        String ownerIndent = indentOf(owner);
        if (ownerIndent == null) {
            owner.insertBefore(child, anchor);
            return;
        }
        Document doc = owner.getOwnerDocument();
        String childIndent = siblingIndent(owner, ownerIndent);
        if (anchor != null) {
            Node prev = anchor.getPreviousSibling();
            Node point = isFormattingText(prev) ? prev : anchor;
            owner.insertBefore(doc.createTextNode(newline(childIndent)), point);
            owner.insertBefore(child, point);
            if (point == anchor) {
                owner.insertBefore(doc.createTextNode(newline(childIndent)), anchor);
            }
            return;
        }
        Node last = owner.getLastChild();
        if (isFormattingText(last)) {
            owner.insertBefore(doc.createTextNode(newline(childIndent)), last);
            owner.insertBefore(child, last);
        } else {
            owner.appendChild(doc.createTextNode(newline(childIndent)));
            owner.appendChild(child);
            owner.appendChild(doc.createTextNode(newline(ownerIndent)));
        }
    }

    /**
     * Removes a direct child together with the whitespace line in front of it, so no blank line with trailing
     * indentation is left behind.
     */
    public static void removeFormatted(Element owner, Node child) {
        Node prev = child.getPreviousSibling();
        if (isFormattingText(prev)) {
            owner.removeChild(prev);
        }
        owner.removeChild(child);
    }

    /** {@link #removeFormatted} for every direct BPMN child with the given local name. */
    public static boolean removeChildrenFormatted(Element owner, String localName) {
        boolean any = false;
        for (Element c : findChildren(owner, localName)) {
            removeFormatted(owner, c);
            any = true;
        }
        return any;
    }

    /** Indentation of an element written on its own line, "" for the document element, null when compact. */
    private static String indentOf(Element el) {
        if (el.getParentNode() instanceof Document) {
            return "";
        }
        Node prev = el.getPreviousSibling();
        return isFormattingText(prev) ? afterNewline(prev.getNodeValue()) : null;
    }

    private static String siblingIndent(Element owner, String ownerIndent) {
        for (Node n = owner.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE && isFormattingText(n.getPreviousSibling())) {
                return afterNewline(n.getPreviousSibling().getNodeValue());
            }
        }
        return ownerIndent + "  ";
    }

    /** A whitespace-only text node that starts a new line. */
    private static boolean isFormattingText(Node n) {
        return n != null && n.getNodeType() == Node.TEXT_NODE && n.getNodeValue().isBlank()
                && n.getNodeValue().indexOf('\n') >= 0;
    }

    private static String afterNewline(String ws) {
        return ws.substring(ws.lastIndexOf('\n') + 1);
    }

    private static String newline(String indent) {
        return "\n" + indent;
    }

    /** Sets a plain (non-expression) text child such as {@code script}. Blank text removes the child. */
    public static void setText(Element owner, String childName, String text) {
        if (isBlank(text)) {
            removeChildren(owner, childName);
            return;
        }
        replaceContent(ensureChild(owner, childName), text);
    }

    /**
     * Creates or updates a {@code tFormalExpression} child. Blank text removes the child.
     * The {@code xsi:type} is written with the owner's BPMN prefix; {@code xmlns:xsi} is declared on
     * the definitions element when missing.
     */
    public static void setExpression(Element owner, String childName, String text, String language) {
        if (isBlank(text)) {
            removeChildren(owner, childName);
            return;
        }
        writeExpression(owner, childName, text, language);
    }

    /** Like {@link #setExpression} but always keeps the child, even with empty text (used for type switches). */
    public static Element writeExpression(Element owner, String childName, String text, String language) {
        Element child = ensureChild(owner, childName);
        String xsi = ensureXsiPrefix(owner.getOwnerDocument().getDocumentElement());
        String prefix = owner.getPrefix();
        String bpmnPrefix = (prefix == null || prefix.isEmpty()) ? "" : prefix + ":";
        child.setAttributeNS(BpmnNamespaces.XSI, xsi + ":" + XSI_TYPE, bpmnPrefix + FORMAL_EXPRESSION);
        if (isBlank(language)) {
            child.removeAttribute("language");
        } else {
            child.setAttribute("language", language);
        }
        replaceContent(child, text == null ? "" : text);
        return child;
    }

    // ---------------------------------------------------------------- xsi

    /** Returns the prefix bound to the XSI namespace on the definitions element, or null if none. */
    public static String findXsiPrefix(Element definitions) {
        NamedNodeMap attrs = definitions.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getName().startsWith("xmlns:") && BpmnNamespaces.XSI.equals(a.getValue())) {
                return a.getName().substring("xmlns:".length());
            }
        }
        return null;
    }

    /** Returns the XSI prefix, declaring {@code xmlns:xsi} on definitions when missing. */
    public static String ensureXsiPrefix(Element definitions) {
        String existing = findXsiPrefix(definitions);
        if (existing != null) {
            return existing;
        }
        definitions.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:xsi", BpmnNamespaces.XSI);
        return "xsi";
    }

    /** Removes an {@code xmlns:<prefix>} declaration added by an edit (used by undo). */
    public static void removeXsiDeclaration(Element definitions, String prefix) {
        if (prefix != null) {
            definitions.removeAttribute("xmlns:" + prefix);
        }
    }

    // ---------------------------------------------------------------- internals

    static String qualify(Element owner, String localName) {
        String prefix = owner.getPrefix();
        return (prefix == null || prefix.isEmpty()) ? localName : prefix + ":" + localName;
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static boolean needsCdata(String text) {
        return (text.indexOf('<') >= 0 || text.indexOf('>') >= 0 || text.indexOf('&') >= 0)
                && !text.contains("]]>");
    }

    private static void replaceContent(Element child, String text) {
        while (child.hasChildNodes()) {
            child.removeChild(child.getFirstChild());
        }
        if (text.isEmpty()) {
            return;
        }
        Document doc = child.getOwnerDocument();
        child.appendChild(needsCdata(text) ? doc.createCDATASection(text) : doc.createTextNode(text));
    }

    /** Rank of a child name in the owner's sequence; unknown BPMN children rank last. */
    private static int rank(List<String> order, String localName) {
        String key = localName;
        if (indexOf(order, "eventDefinition") >= 0 && localName.endsWith("EventDefinition")) {
            key = "eventDefinition";
        } else if (indexOf(order, "loopCharacteristics") >= 0 && localName.endsWith("LoopCharacteristics")) {
            key = "loopCharacteristics";
        } else if (indexOf(order, "flowElement") >= 0 && FLOW_ELEMENT_NAMES.contains(localName)) {
            key = "flowElement";
        } else if (indexOf(order, "artifact") >= 0 && ARTIFACT_NAMES.contains(localName)) {
            key = "artifact";
        }
        int idx = indexOf(order, key);
        return idx < 0 ? Integer.MAX_VALUE : idx;
    }

    private static int indexOf(List<String> order, String key) {
        for (int i = 0; i < order.size(); i++) {
            for (String alt : order.get(i).split("\\|")) {
                if (alt.equals(key)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static List<String> seq(List<String> base, String... more) {
        List<String> out = new ArrayList<>(base);
        out.addAll(List.of(more));
        return List.copyOf(out);
    }
}
