package com.bpmnstudio.core.properties;

import java.util.Objects;

import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Prefix resolution for vendor (engine) namespaces. Files often declare their own prefix for a URI
 * (for example {@code xmlns:act="http://activiti.org/bpmn"}), so the declared prefix always wins. Only when
 * a URI is not declared on definitions is the preferred prefix used, or preferred+N when that prefix is
 * already bound to another URI. Nothing here hard-codes an engine name.
 */
public final class VendorNamespace {

    private VendorNamespace() {
    }

    /** Prefix already declared on definitions for {@code nsUri}, else a free prefix (not declared). */
    public static String prefixFor(Element definitions, String nsUri, String preferredPrefix) {
        Objects.requireNonNull(definitions, "definitions");
        Objects.requireNonNull(nsUri, "nsUri");
        Objects.requireNonNull(preferredPrefix, "preferredPrefix");
        NamedNodeMap attrs = definitions.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getName().startsWith("xmlns:") && nsUri.equals(a.getValue())) {
                return a.getName().substring("xmlns:".length());
            }
        }
        String candidate = preferredPrefix;
        int n = 1;
        while (definitions.hasAttribute("xmlns:" + candidate)) {
            n++;
            candidate = preferredPrefix + n;
        }
        return candidate;
    }

    /** Like {@link #prefixFor} but declares {@code xmlns:<prefix>} on definitions when it is missing. */
    public static String ensureDeclared(Element definitions, String nsUri, String preferredPrefix) {
        String prefix = prefixFor(definitions, nsUri, preferredPrefix);
        if (!definitions.hasAttribute("xmlns:" + prefix)) {
            definitions.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:" + prefix, nsUri);
        }
        return prefix;
    }

    /**
     * Sets (or with a blank value removes) an attribute in a vendor namespace on {@code element}. The
     * namespace is declared on definitions when needed. Must run inside an undoable command.
     */
    public static void setAttribute(Element element, String nsUri, String preferredPrefix, String local, String value) {
        if (value == null || value.isBlank()) {
            element.removeAttributeNS(nsUri, local);
            return;
        }
        String prefix = ensureDeclared(element.getOwnerDocument().getDocumentElement(), nsUri, preferredPrefix);
        element.setAttributeNS(nsUri, prefix + ":" + local, value);
    }

    /** Creates a vendor-namespace element, declaring the namespace on definitions when needed. */
    public static Element createElement(Element context, String nsUri, String preferredPrefix, String local) {
        String prefix = ensureDeclared(context.getOwnerDocument().getDocumentElement(), nsUri, preferredPrefix);
        return context.getOwnerDocument().createElementNS(nsUri, prefix + ":" + local);
    }
}
