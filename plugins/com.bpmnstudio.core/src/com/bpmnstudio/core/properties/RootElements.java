package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/** Helpers for global definitions (messages, signals, errors, escalations, processes). */
public final class RootElements {

    private RootElements() {
    }

    /** Direct BPMN children of definitions with the given local name, in document order. */
    public static List<Element> rootElements(BpmnDocument doc, String localName) {
        List<Element> out = new ArrayList<>();
        for (Element c : BpmnXml.bpmnChildren(doc.getDefinitionsElement())) {
            if (localName.equals(c.getLocalName())) {
                out.add(c);
            }
        }
        return out;
    }

    /** First free id of the form {@code base_N} (N starting at 1), e.g. {@code Message_1}. */
    public static String nextId(BpmnDocument doc, String base) {
        for (int i = 1; ; i++) {
            String candidate = base + "_" + i;
            if (doc.findElementById(candidate) == null) {
                return candidate;
            }
        }
    }

    /**
     * Describes every element whose {@code *Ref} attribute points at {@code id}, e.g.
     * {@code "messageEventDefinition Event_1"}. Empty when nothing references the id.
     */
    public static List<String> referencedBy(BpmnDocument doc, String id) {
        List<String> out = new ArrayList<>();
        if (id == null || id.isBlank()) {
            return out;
        }
        for (Element el : doc.getAllElements()) {
            NamedNodeMap attrs = el.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                Attr a = (Attr) attrs.item(i);
                String name = a.getName();
                if (!name.startsWith("xmlns") && name.endsWith("Ref") && id.equals(a.getValue())) {
                    out.add(el.getLocalName() + " " + el.getAttribute("id"));
                    break;
                }
            }
        }
        return out;
    }

    /** Choice label: the name when set, otherwise the id; names are shown with the id for disambiguation. */
    static String label(Element el) {
        String id = el.getAttribute("id");
        String name = el.getAttribute("name");
        return name.isBlank() ? id : name + " (" + id + ")";
    }

    static boolean isBpmn(Element el) {
        return BpmnNamespaces.BPMN2.equals(el.getNamespaceURI());
    }
}
