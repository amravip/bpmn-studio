package com.bpmnstudio.core.layout;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * How much of a process has diagram layout (BPMNDI shapes and edges). The editor uses it to offer
 * "Generate Layout" when a process has no diagram or only part of one. Counts follow what
 * {@link DiagramLayoutGenerator#generateMissingDi(BpmnDocument)} creates: flow nodes of the first process that the
 * generator can place, and sequence flows whose two ends are such nodes.
 *
 * @param status whether the layout is complete, absent, or partly present
 * @param total number of diagram-relevant elements
 * @param missing number of those without a shape or edge
 */
public record DiagramCoverage(Status status, int total, int missing) {

    public enum Status {
        /** Every diagram-relevant element has a shape or edge, or there is nothing to lay out. */
        COMPLETE,
        /** The process has elements but none has a shape or edge. */
        NONE,
        /** Some, but not all, elements have a shape or edge. */
        PARTIAL
    }

    /** Computes the coverage of the first process in the document. Read-only. */
    public static DiagramCoverage of(BpmnDocument document) {
        List<Element> processes = document.getProcesses();
        if (processes.isEmpty()) {
            return new DiagramCoverage(Status.COMPLETE, 0, 0);
        }
        Set<String> shapeRefs = new HashSet<>();
        Set<String> edgeRefs = new HashSet<>();
        var dom = document.getDom();
        collectRefs(dom.getElementsByTagNameNS(BpmnNamespaces.BPMNDI, "BPMNShape"), shapeRefs);
        collectRefs(dom.getElementsByTagNameNS(BpmnNamespaces.BPMNDI, "BPMNEdge"), edgeRefs);

        int total = 0;
        int covered = 0;
        Set<String> nodeIds = new HashSet<>();
        for (org.w3c.dom.Node child = processes.get(0).getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!(child instanceof Element el) || !BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())) {
                continue;
            }
            String local = el.getLocalName();
            String id = el.getAttribute("id");
            if (id == null || id.isBlank() || !isPlaceable(local)) {
                continue;
            }
            nodeIds.add(id);
            total++;
            if (shapeRefs.contains(id)) {
                covered++;
            }
        }
        for (Element flow : document.getElementsByBpmnLocalName("sequenceFlow")) {
            String id = flow.getAttribute("id");
            if (id == null || id.isBlank()
                    || !nodeIds.contains(flow.getAttribute("sourceRef"))
                    || !nodeIds.contains(flow.getAttribute("targetRef"))) {
                continue;
            }
            total++;
            if (edgeRefs.contains(id)) {
                covered++;
            }
        }

        if (total == 0 || covered == total) {
            return new DiagramCoverage(Status.COMPLETE, total, 0);
        }
        Status status = covered == 0 ? Status.NONE : Status.PARTIAL;
        return new DiagramCoverage(status, total, total - covered);
    }

    private static boolean isPlaceable(String localName) {
        return DiagramLayoutGenerator.EVENT_NODES.contains(localName)
                || DiagramLayoutGenerator.GATEWAY_NODES.contains(localName)
                || DiagramLayoutGenerator.ACTIVITY_NODES.contains(localName);
    }

    private static void collectRefs(org.w3c.dom.NodeList nodes, Set<String> refs) {
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element el) {
                String ref = el.getAttribute("bpmnElement");
                if (ref != null && !ref.isBlank()) {
                    refs.add(ref);
                }
            }
        }
    }
}
