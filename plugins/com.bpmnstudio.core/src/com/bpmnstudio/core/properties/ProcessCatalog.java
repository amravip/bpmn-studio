package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;

import com.bpmnstudio.core.xml.BpmnNamespaces;
import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * Lists the processes declared in a BPMN document without loading it into the editor.
 * Used to offer call-activity targets from other workspace files.
 */
public final class ProcessCatalog {

    private ProcessCatalog() {
    }

    /**
     * Returns one choice per top-level {@code process} with an id (value = id, label = name or id).
     * Parsing uses the hardened {@link XmlSecurity} parser. Null, empty, malformed or non-BPMN input
     * yields an empty list; this method never throws.
     */
    public static List<Choice> readProcesses(byte[] xml) {
        if (xml == null || xml.length == 0) {
            return List.of();
        }
        try {
            Element root = XmlSecurity.parseSecurely(xml).getDocumentElement();
            if (root == null || !"definitions".equals(root.getLocalName())
                    || !BpmnNamespaces.BPMN2.equals(root.getNamespaceURI())) {
                return List.of();
            }
            List<Choice> out = new ArrayList<>();
            for (Element p : BpmnXml.bpmnChildren(root)) {
                String id = p.getAttribute("id");
                if (!"process".equals(p.getLocalName()) || id.isBlank()) {
                    continue;
                }
                String name = p.getAttribute("name");
                out.add(new Choice(id, name.isBlank() ? id : name));
            }
            return List.copyOf(out);
        } catch (Exception | StackOverflowError e) {
            return List.of();
        }
    }
}
