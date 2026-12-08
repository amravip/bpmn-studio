package com.bpmnstudio.runtime.activitifamily;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.runtime.api.ClassReference;

/** Collects the Java classes an Activiti or Flowable document names, without loading any of them. */
final class FamilyClassReferences {

    private FamilyClassReferences() {
    }

    static List<ClassReference> collect(BpmnDocument doc, ActivitiDialect d) {
        List<ClassReference> out = new ArrayList<>();
        Element root = doc.getDefinitionsElement();
        if (root != null) {
            walk(root, d, null, out);
        }
        return out;
    }

    private static void walk(Element el, ActivitiDialect d, String ownerId, List<ClassReference> out) {
        String id = el.getAttribute("id");
        String owner = id.isBlank() ? ownerId : id;
        String ns = el.getNamespaceURI();
        String local = el.getLocalName();
        if (d.namespaceUri().equals(ns)) {
            String cls = el.getAttribute("class").trim();
            switch (local) {
                case "executionListener" -> add(out, owner, cls, d.executionListenerType(), "execution listener");
                case "taskListener" -> add(out, owner, cls, d.taskListenerType(), "task listener");
                case "eventListener" -> add(out, owner, cls, d.eventListenerType(), "event listener");
                case "mapException" -> add(out, owner, el.getTextContent().trim(), "java.lang.Throwable",
                        "mapped exception");
                default -> {
                }
            }
        } else if (ActivitiFamilySections.SERVICE_LIKE.contains(local)) {
            add(out, owner, el.getAttributeNS(d.namespaceUri(), "class").trim(), d.javaDelegateType(),
                    "Java delegate");
        }
        for (Node c = el.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element child) {
                walk(child, d, owner, out);
            }
        }
    }

    private static void add(List<ClassReference> out, String owner, String cls, String supertype, String role) {
        if (!cls.isEmpty() && !cls.contains("${") && !cls.contains("#{")) {
            out.add(new ClassReference(owner, cls, List.of(supertype), role));
        }
    }
}
