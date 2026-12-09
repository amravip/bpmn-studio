package com.bpmnstudio.core.layout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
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
        Element process = processes.get(0);
        String processId = process.getAttribute("id");

        // Plan everything read-only first: a document that is already complete must come out byte-identical,
        // so no namespace declaration or diagram element may be added unless something is actually generated.
        Element existingDiagram = findChild(root, BpmnNamespaces.BPMNDI, "BPMNDiagram");
        Element existingPlane = existingDiagram == null
                ? null : findChild(existingDiagram, BpmnNamespaces.BPMNDI, "BPMNPlane");
        Map<String, Bounds> existingBounds = existingPlane == null
                ? new HashMap<>() : collectExistingShapeBounds(existingPlane);
        Set<String> existingEdges = existingPlane == null
                ? new HashSet<>() : collectExistingEdgeRefs(existingPlane);

        List<PendingShape> shapes = new ArrayList<>();
        List<PendingEdge> edges = new ArrayList<>();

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
                        shapes.add(new PendingShape(id, new Bounds(cursorX, y, w, h)));
                        existingBounds.put(id, new Bounds(cursorX, y, w, h));
                        cursorX += w + 80;
                        col++;
                        if (col >= 6) {
                            col = 0;
                            cursorX = 160;
                            cursorY += 150;
                        }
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
                edges.add(new PendingEdge(flowId, src, tgt));
            }
        }

        int createdCount = shapes.size() + edges.size();
        if (createdCount == 0) {
            return 0;
        }

        // Reuse the prefixes the file already binds to the DI namespaces (e.g. Activiti's omgdc/omgdi).
        String bpmndi = diPrefix(root, BpmnNamespaces.BPMNDI, "bpmndi");
        String dc = diPrefix(root, BpmnNamespaces.DC, "dc");
        String di = diPrefix(root, BpmnNamespaces.DI, "di");

        Element diagram = existingDiagram != null
                ? existingDiagram : createDiagram(dom, root, processId, bpmndi);
        Element plane = existingPlane != null
                ? existingPlane : createPlane(dom, diagram, processId, bpmndi);

        for (PendingShape pending : shapes) {
            Bounds b = pending.bounds();
            Element shape = dom.createElementNS(BpmnNamespaces.BPMNDI, bpmndi + ":BPMNShape");
            shape.setAttribute("id", "Shape_" + pending.id());
            shape.setAttribute("bpmnElement", pending.id());
            Element bounds = dom.createElementNS(BpmnNamespaces.DC, dc + ":Bounds");
            bounds.setAttribute("x", String.valueOf(b.x));
            bounds.setAttribute("y", String.valueOf(b.y));
            bounds.setAttribute("width", String.valueOf(b.w));
            bounds.setAttribute("height", String.valueOf(b.h));
            shape.appendChild(bounds);
            plane.appendChild(shape);
        }

        for (PendingEdge pending : edges) {
            Bounds src = pending.src();
            Bounds tgt = pending.tgt();
            Element edge = dom.createElementNS(BpmnNamespaces.BPMNDI, bpmndi + ":BPMNEdge");
            edge.setAttribute("id", "Edge_" + pending.flowId());
            edge.setAttribute("bpmnElement", pending.flowId());

            Element wp1 = dom.createElementNS(BpmnNamespaces.DI, di + ":waypoint");
            wp1.setAttribute("x", String.valueOf(src.x + src.w));
            wp1.setAttribute("y", String.valueOf(src.y + src.h / 2));

            Element wp2 = dom.createElementNS(BpmnNamespaces.DI, di + ":waypoint");
            wp2.setAttribute("x", String.valueOf(tgt.x));
            wp2.setAttribute("y", String.valueOf(tgt.y + tgt.h / 2));

            edge.appendChild(wp1);
            edge.appendChild(wp2);
            plane.appendChild(edge);
        }

        document.markDirty();
        return createdCount;
    }

    /**
     * Returns the prefix the root already binds to {@code uri}, or declares {@code preferred} (suffixed if that
     * name is taken by another namespace) and returns it.
     */
    private static String diPrefix(Element root, String uri, String preferred) {
        NamedNodeMap attrs = root.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr attr = (Attr) attrs.item(i);
            if (attr.getName().startsWith("xmlns:") && uri.equals(attr.getValue())) {
                return attr.getName().substring("xmlns:".length());
            }
        }
        String prefix = preferred;
        for (int n = 1; root.hasAttribute("xmlns:" + prefix); n++) {
            prefix = preferred + n;
        }
        root.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:" + prefix, uri);
        return prefix;
    }

    private static Element createDiagram(Document dom, Element root, String processId, String bpmndi) {
        Element diagram = dom.createElementNS(BpmnNamespaces.BPMNDI, bpmndi + ":BPMNDiagram");
        diagram.setAttribute("id", "BPMNDiagram_" + processId);
        root.appendChild(diagram);
        return diagram;
    }

    private static Element createPlane(Document dom, Element diagram, String processId, String bpmndi) {
        Element plane = dom.createElementNS(BpmnNamespaces.BPMNDI, bpmndi + ":BPMNPlane");
        plane.setAttribute("id", "BPMNPlane_" + processId);
        plane.setAttribute("bpmnElement", processId);
        diagram.appendChild(plane);
        return plane;
    }

    private static Element findChild(Element parent, String namespaceUri, String localName) {
        Node c = parent.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && namespaceUri.equals(el.getNamespaceURI())
                    && localName.equals(el.getLocalName())) {
                return el;
            }
            c = c.getNextSibling();
        }
        return null;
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
        Set<String> set = new HashSet<>();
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

    private record PendingShape(String id, Bounds bounds) {
    }

    private record PendingEdge(String flowId, Bounds src, Bounds tgt) {
    }
}
