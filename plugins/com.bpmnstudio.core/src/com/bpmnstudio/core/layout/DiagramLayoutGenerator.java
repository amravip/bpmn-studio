package com.bpmnstudio.core.layout;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Explicit user-triggered BPMNDI layout generator/repairer for BPMN files with
 * missing or incomplete diagram geometry (FR-02, FR-04).
 * Never invoked automatically on open.
 */
public final class DiagramLayoutGenerator {

    private static final Set<String> EVENT_NODES = Set.of(
            "startEvent", "endEvent", "intermediateCatchEvent", "intermediateThrowEvent", "boundaryEvent"
    );

    private static final Set<String> GATEWAY_NODES = Set.of(
            "exclusiveGateway", "parallelGateway", "inclusiveGateway", "eventBasedGateway", "complexGateway"
    );

    private static final Set<String> ACTIVITY_NODES = Set.of(
            "task", "userTask", "serviceTask", "scriptTask", "manualTask",
            "businessRuleTask", "sendTask", "receiveTask", "callActivity",
            "subProcess", "transaction", "adHocSubProcess"
    );

    private DiagramLayoutGenerator() {
    }

    public static int generateMissingDi(BpmnDocument document) {
        List<Element> processes = document.getProcesses();
        if (processes.isEmpty()) {
            return 0;
        }

        Document dom = document.getDom();
        Element root = document.getDefinitionsElement();
        ensureDiNamespaces(root);

        int createdCount = 0;
        Element process = processes.get(0);
        String processId = process.getAttribute("id");

        Element diagram = findOrCreateDiagram(dom, root, processId);
        Element plane = findOrCreatePlane(dom, diagram, processId);

        Map<String, Bounds> existingBounds = collectExistingShapeBounds(plane);
        Set<String> existingEdges = collectExistingEdgeRefs(plane);

        int cursorX = 160;
        int cursorY = 140;
        int col = 0;

        Node child = process.getFirstChild();
        while (child != null) {
            if (child instanceof Element el && BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())) {
                String local = el.getLocalName();
                String id = el.getAttribute("id");
                if (id != null && !id.isBlank() && !existingBounds.containsKey(id)) {
                    int w = 0;
                    int h = 0;
                    if (EVENT_NODES.contains(local)) {
                        w = 36;
                        h = 36;
                    } else if (GATEWAY_NODES.contains(local)) {
                        w = 50;
                        h = 50;
                    } else if (ACTIVITY_NODES.contains(local)) {
                        w = 100;
                        h = 80;
                    }
                    if (w > 0) {
                        int y = cursorY + (80 - h) / 2;
                        Element shape = dom.createElementNS(BpmnNamespaces.BPMNDI, "bpmndi:BPMNShape");
                        shape.setAttribute("id", "Shape_" + id);
                        shape.setAttribute("bpmnElement", id);
                        Element bounds = dom.createElementNS(BpmnNamespaces.DC, "dc:Bounds");
                        bounds.setAttribute("x", String.valueOf(cursorX));
                        bounds.setAttribute("y", String.valueOf(y));
                        bounds.setAttribute("width", String.valueOf(w));
                        bounds.setAttribute("height", String.valueOf(h));
                        shape.appendChild(bounds);
                        plane.appendChild(shape);

                        existingBounds.put(id, new Bounds(cursorX, y, w, h));
                        cursorX += w + 80;
                        col++;
                        if (col >= 6) {
                            col = 0;
                            cursorX = 160;
                            cursorY += 150;
                        }
                        createdCount++;
                    }
                }
            }
            child = child.getNextSibling();
        }

        // Generate edges for sequenceFlows lacking BPMNEdge
        for (Element flow : document.getElementsByBpmnLocalName("sequenceFlow")) {
            String flowId = flow.getAttribute("id");
            if (flowId == null || flowId.isBlank() || existingEdges.contains(flowId)) {
                continue;
            }
            Bounds src = existingBounds.get(flow.getAttribute("sourceRef"));
            Bounds tgt = existingBounds.get(flow.getAttribute("targetRef"));
            if (src != null && tgt != null) {
                Element edge = dom.createElementNS(BpmnNamespaces.BPMNDI, "bpmndi:BPMNEdge");
                edge.setAttribute("id", "Edge_" + flowId);
                edge.setAttribute("bpmnElement", flowId);

                Element wp1 = dom.createElementNS(BpmnNamespaces.DI, "di:waypoint");
                wp1.setAttribute("x", String.valueOf(src.x + src.w));
                wp1.setAttribute("y", String.valueOf(src.y + src.h / 2));

                Element wp2 = dom.createElementNS(BpmnNamespaces.DI, "di:waypoint");
                wp2.setAttribute("x", String.valueOf(tgt.x));
                wp2.setAttribute("y", String.valueOf(tgt.y + tgt.h / 2));

                edge.appendChild(wp1);
                edge.appendChild(wp2);
                plane.appendChild(edge);
                createdCount++;
            }
        }

        if (createdCount > 0) {
            document.markDirty();
        }
        return createdCount;
    }

    private static void ensureDiNamespaces(Element root) {
        if (!root.hasAttribute("xmlns:bpmndi")) {
            root.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:bpmndi", BpmnNamespaces.BPMNDI);
        }
        if (!root.hasAttribute("xmlns:dc")) {
            root.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:dc", BpmnNamespaces.DC);
        }
        if (!root.hasAttribute("xmlns:di")) {
            root.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:di", BpmnNamespaces.DI);
        }
    }

    private static Element findOrCreateDiagram(Document dom, Element root, String processId) {
        Node c = root.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && BpmnNamespaces.BPMNDI.equals(el.getNamespaceURI())
                    && "BPMNDiagram".equals(el.getLocalName())) {
                return el;
            }
            c = c.getNextSibling();
        }
        Element diagram = dom.createElementNS(BpmnNamespaces.BPMNDI, "bpmndi:BPMNDiagram");
        diagram.setAttribute("id", "BPMNDiagram_" + processId);
        root.appendChild(diagram);
        return diagram;
    }

    private static Element findOrCreatePlane(Document dom, Element diagram, String processId) {
        Node c = diagram.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && BpmnNamespaces.BPMNDI.equals(el.getNamespaceURI())
                    && "BPMNPlane".equals(el.getLocalName())) {
                return el;
            }
            c = c.getNextSibling();
        }
        Element plane = dom.createElementNS(BpmnNamespaces.BPMNDI, "bpmndi:BPMNPlane");
        plane.setAttribute("id", "BPMNPlane_" + processId);
        plane.setAttribute("bpmnElement", processId);
        diagram.appendChild(plane);
        return plane;
    }

    private static Map<String, Bounds> collectExistingShapeBounds(Element plane) {
        Map<String, Bounds> map = new HashMap<>();
        Node c = plane.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && "BPMNShape".equals(el.getLocalName())) {
                String ref = el.getAttribute("bpmnElement");
                Node bc = el.getFirstChild();
                while (bc != null) {
                    if (bc instanceof Element bEl && "Bounds".equals(bEl.getLocalName())) {
                        int x = parseInt(bEl.getAttribute("x"), 0);
                        int y = parseInt(bEl.getAttribute("y"), 0);
                        int w = parseInt(bEl.getAttribute("width"), 100);
                        int h = parseInt(bEl.getAttribute("height"), 80);
                        map.put(ref, new Bounds(x, y, w, h));
                    }
                    bc = bc.getNextSibling();
                }
            }
            c = c.getNextSibling();
        }
        return map;
    }

    private static Set<String> collectExistingEdgeRefs(Element plane) {
        Set<String> set = new java.util.HashSet<>();
        Node c = plane.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && "BPMNEdge".equals(el.getLocalName())) {
                set.add(el.getAttribute("bpmnElement"));
            }
            c = c.getNextSibling();
        }
        return set;
    }

    private static int parseInt(String s, int fallback) {
        try {
            return (int) Math.round(Double.parseDouble(s));
        } catch (Exception e) {
            return fallback;
        }
    }

    private record Bounds(int x, int y, int w, int h) {
    }
}
