package com.bpmnstudio.core.layout;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Chooses where a newly added shape should go so that it overlaps nothing. New shapes go to the right of the
 * rightmost existing shape, vertically centred on it, so they never cover or get covered by the diagram and the
 * user can see them without scrolling far.
 */
public final class FreeSpacePlacement {

    /** Gap between the rightmost existing shape and a new one, in diagram units. */
    public static final int GAP = 60;
    /** Where the first shape goes on an empty diagram: the centre of a default task, as {@link DiagramLayoutGenerator} starts. */
    public static final Centre FIRST_CENTRE = new Centre(210, 180);

    /** An axis-aligned box in diagram coordinates. */
    public record Rect(double x, double y, double width, double height) {

        public double right() {
            return x + width;
        }

        public double bottom() {
            return y + height;
        }

        /** True when the two boxes share any area (touching edges do not count). */
        public boolean overlaps(Rect other) {
            return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
        }
    }

    /** The centre point a new shape should be created at (bpmn-js creates shapes around their centre). */
    public record Centre(int x, int y) {
    }

    private FreeSpacePlacement() {
    }

    /**
     * Returns the centre for a new shape of the given size, to the right of every shape in {@code occupied}.
     * With no shapes, returns {@link #FIRST_CENTRE}.
     */
    public static Centre centreRightOf(List<Rect> occupied, int width, int height) {
        if (occupied == null || occupied.isEmpty()) {
            return FIRST_CENTRE;
        }
        Rect rightmost = occupied.get(0);
        for (Rect rect : occupied) {
            if (rect.right() > rightmost.right()) {
                rightmost = rect;
            }
        }
        int x = (int) Math.round(rightmost.right() + GAP + width / 2.0);
        int y = (int) Math.round(rightmost.y() + rightmost.height() / 2.0);
        return new Centre(x, y);
    }

    /** The centre for a new shape of the given size in the document's diagram, placed in free space. */
    public static Centre centreFor(BpmnDocument document, int width, int height) {
        return centreRightOf(occupiedShapes(document), width, height);
    }

    /** Bounds of every BPMNShape in the document's diagram. Read-only. */
    public static List<Rect> occupiedShapes(BpmnDocument document) {
        List<Rect> rects = new ArrayList<>();
        NodeList shapes = document.getDom().getElementsByTagNameNS(BpmnNamespaces.BPMNDI, "BPMNShape");
        for (int i = 0; i < shapes.getLength(); i++) {
            if (!(shapes.item(i) instanceof Element shape)) {
                continue;
            }
            NodeList bounds = shape.getElementsByTagNameNS(BpmnNamespaces.DC, "Bounds");
            if (bounds.getLength() == 0 || !(bounds.item(0) instanceof Element b)) {
                continue;
            }
            try {
                rects.add(new Rect(
                        Double.parseDouble(b.getAttribute("x")),
                        Double.parseDouble(b.getAttribute("y")),
                        Double.parseDouble(b.getAttribute("width")),
                        Double.parseDouble(b.getAttribute("height"))));
            } catch (NumberFormatException ignored) {
                // a shape with unreadable bounds takes no space we can reason about
            }
        }
        return rects;
    }
}
