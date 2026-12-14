package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.layout.FreeSpacePlacement;
import com.bpmnstudio.core.layout.FreeSpacePlacement.Centre;
import com.bpmnstudio.core.layout.FreeSpacePlacement.Rect;
import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Custom tasks added from the properties panel go to free space: right of the rightmost shape, so the new shape never
 * overlaps an existing one, whatever the diagram's layout.
 */
public class FreeSpacePlacementTest {

    /** Centre of a 100 by 80 task whose box is the given centre, as a box in diagram coordinates. */
    private static Rect boxAround(Centre c, int width, int height) {
        return new Rect(c.x() - width / 2.0, c.y() - height / 2.0, width, height);
    }

    @Test
    void emptyDiagramUsesTheFirstSpot() {
        assertEquals(FreeSpacePlacement.FIRST_CENTRE, FreeSpacePlacement.centreRightOf(List.of(), 100, 80));
    }

    @Test
    void newShapeGoesRightOfTheRightmostShapeAndOverlapsNothing() {
        List<Rect> occupied = List.of(
                new Rect(100, 100, 100, 80),
                new Rect(400, 200, 100, 80),
                new Rect(250, 500, 100, 80));

        Centre centre = FreeSpacePlacement.centreRightOf(occupied, 100, 80);

        Rect created = boxAround(centre, 100, 80);
        for (Rect rect : occupied) {
            assertFalse(created.overlaps(rect), "new box " + created + " overlaps " + rect);
        }
        // Right of the rightmost shape (right edge 500) with the gap, and centred on that shape vertically (y 200..280).
        assertEquals(610, centre.x());
        assertEquals(240, centre.y());
    }

    @Test
    void touchingEdgesAreNotAnOverlap() {
        Rect a = new Rect(0, 0, 100, 80);

        assertFalse(a.overlaps(new Rect(100, 0, 100, 80)));
        assertFalse(a.overlaps(new Rect(0, 80, 100, 80)));
        assertTrue(a.overlaps(new Rect(99, 79, 100, 80)));
    }

    @Test
    void occupiedShapesReadTheDiagramBounds() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                             xmlns:dc="http://www.omg.org/spec/DD/20100524/DC" id="defs" targetNamespace="urn:test">
                  <process id="p1" isExecutable="true"><task id="t1"/><task id="t2"/></process>
                  <bpmndi:BPMNDiagram id="d1">
                    <bpmndi:BPMNPlane id="pl1" bpmnElement="p1">
                      <bpmndi:BPMNShape id="s1" bpmnElement="t1"><dc:Bounds x="100" y="100" width="100" height="80"/></bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="s2" bpmnElement="t2"><dc:Bounds x="400" y="200" width="100" height="80"/></bpmndi:BPMNShape>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </definitions>
                """;
        BpmnDocument document = BpmnDocument.fromString(xml);

        List<Rect> occupied = FreeSpacePlacement.occupiedShapes(document);

        assertEquals(2, occupied.size());
        assertEquals(new Centre(610, 240), FreeSpacePlacement.centreFor(document, 100, 80));
    }
}
