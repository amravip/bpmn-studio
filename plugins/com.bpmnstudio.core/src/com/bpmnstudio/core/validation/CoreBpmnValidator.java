package com.bpmnstudio.core.validation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Engine-independent OMG BPMN 2.0.2 semantic and structural validator (FR-03, FR-06).
 */
public final class CoreBpmnValidator implements IBpmnValidator {

    private static final Set<String> ACTIVITY_TYPES = Set.of(
            "task", "userTask", "serviceTask", "scriptTask", "manualTask",
            "businessRuleTask", "sendTask", "receiveTask", "callActivity",
            "subProcess", "transaction", "adHocSubProcess"
    );

    private static final Set<String> FLOW_NODE_TYPES = Set.of(
            "task", "userTask", "serviceTask", "scriptTask", "manualTask",
            "businessRuleTask", "sendTask", "receiveTask", "callActivity",
            "subProcess", "transaction", "adHocSubProcess",
            "startEvent", "endEvent", "intermediateCatchEvent", "intermediateThrowEvent", "boundaryEvent",
            "exclusiveGateway", "parallelGateway", "inclusiveGateway", "eventBasedGateway", "complexGateway"
    );

    @Override
    public List<ValidationIssue> validate(BpmnDocument document) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (document == null || document.getDefinitionsElement() == null) {
            issues.add(ValidationIssue.error(
                    "core.xml.missingDefinitions",
                    ValidationCategory.XML_WELL_FORMEDNESS,
                    null,
                    "Missing BPMN 2.0 <definitions> root element."));
            return issues;
        }

        // 1. Collect all IDs and detect duplicates
        Map<String, Element> byId = new HashMap<>();
        Set<String> reportedDuplicates = new HashSet<>();
        for (Element el : document.getAllElements()) {
            String id = el.getAttribute("id");
            if (id != null && !id.isBlank()) {
                if (byId.containsKey(id) && reportedDuplicates.add(id)) {
                    issues.add(ValidationIssue.error(
                            "core.id.duplicate",
                            ValidationCategory.BPMN_SEMANTIC,
                            id,
                            "Duplicate BPMN element ID '" + id + "' found in document."));
                } else {
                    byId.put(id, el);
                }
            }
        }

        // 2. Validate sequence flows (sourceRef, targetRef, cross-process illegality, start/end constraints)
        Map<String, List<Element>> outgoingByNode = new HashMap<>();
        Map<String, List<Element>> incomingByNode = new HashMap<>();

        for (Element flow : document.getElementsByBpmnLocalName("sequenceFlow")) {
            String flowId = flow.getAttribute("id");
            String sourceRef = flow.getAttribute("sourceRef");
            String targetRef = flow.getAttribute("targetRef");

            Element source = byId.get(sourceRef);
            Element target = byId.get(targetRef);

            if (sourceRef == null || sourceRef.isBlank() || source == null) {
                issues.add(ValidationIssue.error(
                        "core.sequenceFlow.unresolvedSource",
                        ValidationCategory.BPMN_SEMANTIC,
                        flowId,
                        "Sequence flow '" + flowId + "' references unknown sourceRef '" + sourceRef + "'."));
            }
            if (targetRef == null || targetRef.isBlank() || target == null) {
                issues.add(ValidationIssue.error(
                        "core.sequenceFlow.unresolvedTarget",
                        ValidationCategory.BPMN_SEMANTIC,
                        flowId,
                        "Sequence flow '" + flowId + "' references unknown targetRef '" + targetRef + "'."));
            }

            if (source != null && target != null) {
                outgoingByNode.computeIfAbsent(sourceRef, k -> new ArrayList<>()).add(flow);
                incomingByNode.computeIfAbsent(targetRef, k -> new ArrayList<>()).add(flow);

                // Sequence flow cannot cross process boundaries (BPMN 2.0.2 Table 8.3)
                Element sourceOwner = findEnclosingContainer(source);
                Element targetOwner = findEnclosingContainer(target);
                if (sourceOwner != null && targetOwner != null && sourceOwner != targetOwner) {
                    issues.add(ValidationIssue.error(
                            "core.sequenceFlow.crossContainer",
                            ValidationCategory.BPMN_SEMANTIC,
                            flowId,
                            "Sequence flow '" + flowId + "' must not cross process or subprocess boundaries; use a message flow between pools."));
                }

                // End event cannot have outgoing sequence flows
                if ("endEvent".equals(source.getLocalName())) {
                    issues.add(ValidationIssue.error(
                            "core.endEvent.outgoingFlow",
                            ValidationCategory.BPMN_SEMANTIC,
                            sourceRef,
                            "End event '" + sourceRef + "' cannot have an outgoing sequence flow ('" + flowId + "')."));
                }

                // Start event cannot have incoming sequence flows
                if ("startEvent".equals(target.getLocalName())) {
                    issues.add(ValidationIssue.error(
                            "core.startEvent.incomingFlow",
                            ValidationCategory.BPMN_SEMANTIC,
                            targetRef,
                            "Start event '" + targetRef + "' cannot have an incoming sequence flow ('" + flowId + "')."));
                }
            }
        }

        // 3. Validate message flows (must reference existing nodes in different participants/pools)
        for (Element msgFlow : document.getElementsByBpmnLocalName("messageFlow")) {
            String flowId = msgFlow.getAttribute("id");
            String sourceRef = msgFlow.getAttribute("sourceRef");
            String targetRef = msgFlow.getAttribute("targetRef");
            Element source = byId.get(sourceRef);
            Element target = byId.get(targetRef);

            if (source == null) {
                issues.add(ValidationIssue.error(
                        "core.messageFlow.unresolvedSource",
                        ValidationCategory.BPMN_SEMANTIC,
                        flowId,
                        "Message flow '" + flowId + "' references unknown sourceRef '" + sourceRef + "'."));
            }
            if (target == null) {
                issues.add(ValidationIssue.error(
                        "core.messageFlow.unresolvedTarget",
                        ValidationCategory.BPMN_SEMANTIC,
                        flowId,
                        "Message flow '" + flowId + "' references unknown targetRef '" + targetRef + "'."));
            }
            if (source != null && target != null) {
                Element sourceProc = findEnclosingProcess(source);
                Element targetProc = findEnclosingProcess(target);
                if (sourceProc != null && sourceProc == targetProc) {
                    issues.add(ValidationIssue.error(
                            "core.messageFlow.samePool",
                            ValidationCategory.BPMN_SEMANTIC,
                            flowId,
                            "Message flow '" + flowId + "' cannot connect elements within the same process/pool."));
                }
            }
        }

        // 4. Validate boundary events (must attach to an activity)
        for (Element boundary : document.getElementsByBpmnLocalName("boundaryEvent")) {
            String id = boundary.getAttribute("id");
            String attachedTo = boundary.getAttribute("attachedToRef");
            Element host = byId.get(attachedTo);
            if (attachedTo == null || attachedTo.isBlank() || host == null) {
                issues.add(ValidationIssue.error(
                        "core.boundaryEvent.unresolvedAttachment",
                        ValidationCategory.BPMN_SEMANTIC,
                        id,
                        "Boundary event '" + id + "' must reference a valid attachedToRef activity."));
            } else if (!ACTIVITY_TYPES.contains(host.getLocalName())) {
                issues.add(ValidationIssue.error(
                        "core.boundaryEvent.invalidHost",
                        ValidationCategory.BPMN_SEMANTIC,
                        id,
                        "Boundary event '" + id + "' is attached to non-activity element '" + attachedTo + "' (" + host.getLocalName() + ")."));
            }
        }

        // 5. Validate default flow references and gateway branching conditions
        for (Element el : document.getAllElements()) {
            if (!BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())) {
                continue;
            }
            String id = el.getAttribute("id");
            String localName = el.getLocalName();

            if (el.hasAttribute("default")) {
                String defaultFlowId = el.getAttribute("default");
                Element defaultFlow = byId.get(defaultFlowId);
                if (defaultFlow == null || !"sequenceFlow".equals(defaultFlow.getLocalName())
                        || !id.equals(defaultFlow.getAttribute("sourceRef"))) {
                    issues.add(ValidationIssue.error(
                            "core.gateway.invalidDefaultFlow",
                            ValidationCategory.BPMN_SEMANTIC,
                            id,
                            "Element '" + id + "' declares default flow '" + defaultFlowId + "' which is not an outgoing sequence flow of this element."));
                }
            }

            if ("exclusiveGateway".equals(localName) || "inclusiveGateway".equals(localName)) {
                List<Element> outs = outgoingByNode.getOrDefault(id, List.of());
                if (outs.size() > 1) {
                    String defaultId = el.getAttribute("default");
                    for (Element outFlow : outs) {
                        String outId = outFlow.getAttribute("id");
                        if (outId.equals(defaultId)) {
                            continue;
                        }
                        if (!hasChildLocalName(outFlow, "conditionExpression")) {
                            issues.add(ValidationIssue.warning(
                                    "core.gateway.missingCondition",
                                    ValidationCategory.BPMN_SEMANTIC,
                                    outId,
                                    "Outgoing sequence flow '" + outId + "' from diverging " + localName + " '" + id
                                            + "' has no conditionExpression and is not marked as the default flow."));
                        }
                    }
                }
            }

            // Reachability warning for disconnected flow nodes in executable processes
            if (FLOW_NODE_TYPES.contains(localName) && !"startEvent".equals(localName)
                    && !"endEvent".equals(localName) && !"boundaryEvent".equals(localName)) {
                Element proc = findEnclosingProcess(el);
                if (proc != null && "true".equalsIgnoreCase(proc.getAttribute("isExecutable"))) {
                    boolean hasIn = !incomingByNode.getOrDefault(id, List.of()).isEmpty();
                    boolean hasOut = !outgoingByNode.getOrDefault(id, List.of()).isEmpty();
                    if (!hasIn && !hasOut) {
                        issues.add(ValidationIssue.warning(
                                "core.flowNode.disconnected",
                                ValidationCategory.BPMN_SEMANTIC,
                                id,
                                "Flow node '" + id + "' has no incoming or outgoing sequence flows in executable process."));
                    }
                }
            }
        }

        // 6. Validate BPMNDI references and detect missing diagram interchange
        if (!document.hasDiagramInterchange() && !document.getProcesses().isEmpty()) {
            issues.add(ValidationIssue.info(
                    "core.di.missingDiagram",
                    ValidationCategory.BPMN_SEMANTIC,
                    document.getDefinitionsElement().getAttribute("id"),
                    "BPMN file has no BPMNDI diagram shapes. Use 'Generate/Repair Diagram Layout' to create diagram geometry without altering semantics.",
                    "generateDiagramLayout"));
        }

        return issues;
    }

    private static Element findEnclosingContainer(Element element) {
        Node parent = element.getParentNode();
        while (parent instanceof Element el) {
            if (BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())) {
                String name = el.getLocalName();
                if ("process".equals(name) || "subProcess".equals(name)
                        || "transaction".equals(name) || "adHocSubProcess".equals(name)) {
                    return el;
                }
            }
            parent = parent.getParentNode();
        }
        return null;
    }

    private static Element findEnclosingProcess(Element element) {
        Node parent = element.getParentNode();
        while (parent instanceof Element el) {
            if (BpmnNamespaces.BPMN2.equals(el.getNamespaceURI()) && "process".equals(el.getLocalName())) {
                return el;
            }
            parent = parent.getParentNode();
        }
        return null;
    }

    private static boolean hasChildLocalName(Element parent, String localName) {
        Node c = parent.getFirstChild();
        while (c != null) {
            if (c.getNodeType() == Node.ELEMENT_NODE
                    && localName.equals(c.getLocalName())
                    && BpmnNamespaces.BPMN2.equals(c.getNamespaceURI())) {
                return true;
            }
            c = c.getNextSibling();
        }
        return false;
    }
}
