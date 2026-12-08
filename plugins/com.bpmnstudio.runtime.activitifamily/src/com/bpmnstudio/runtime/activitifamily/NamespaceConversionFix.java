package com.bpmnstudio.runtime.activitifamily;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DocumentEditCommand;
import com.bpmnstudio.core.properties.VendorNamespace;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.IQuickFix;

/**
 * Rewrites every element and attribute of one family namespace into the other one, in a single undoable
 * command. The target prefix is the file's own declaration when present. The old declaration is removed
 * when nothing uses it any more.
 */
final class NamespaceConversionFix implements IQuickFix {

    private final ActivitiDialect from;
    private final ActivitiDialect to;

    NamespaceConversionFix(ActivitiDialect from, ActivitiDialect to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public String getId() {
        return to.preferredPrefix() + ".convertForeignNamespace";
    }

    @Override
    public String getLabel() {
        return "Convert " + from.preferredPrefix() + ": extensions to " + to.preferredPrefix() + ":";
    }

    @Override
    public String getPreviewDescription() {
        return "Rewrites every " + from.preferredPrefix() + ": element and attribute to the " + to.engineName()
                + " namespace " + to.namespaceUri() + " and removes the old namespace declaration when unused.";
    }

    @Override
    public ICommand createCommand(BpmnDocument document, ValidationIssue issue) {
        return new DocumentEditCommand(document, getLabel(), defs -> convert(defs));
    }

    private void convert(Element defs) {
        Document dom = defs.getOwnerDocument();
        String toPrefix = VendorNamespace.ensureDeclared(defs, to.namespaceUri(), to.preferredPrefix());
        List<Element> all = collect(defs);
        for (Element e : all) {
            List<Attr> foreign = new ArrayList<>();
            NamedNodeMap attrs = e.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                Attr a = (Attr) attrs.item(i);
                if (from.namespaceUri().equals(a.getNamespaceURI())) {
                    foreign.add(a);
                }
            }
            for (Attr a : foreign) {
                String value = a.getValue();
                e.removeAttributeNode(a);
                e.setAttributeNS(to.namespaceUri(), toPrefix + ":" + a.getLocalName(), value);
            }
        }
        for (Element e : all) {
            if (!from.namespaceUri().equals(e.getNamespaceURI()) || e.getParentNode() == null) {
                continue;
            }
            Element renamed = dom.createElementNS(to.namespaceUri(), toPrefix + ":" + e.getLocalName());
            NamedNodeMap attrs = e.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                Attr a = (Attr) attrs.item(i);
                renamed.setAttributeNS(a.getNamespaceURI(), a.getName(), a.getValue());
            }
            while (e.hasChildNodes()) {
                renamed.appendChild(e.getFirstChild());
            }
            e.getParentNode().replaceChild(renamed, e);
        }
        removeUnusedDeclaration(defs, from.namespaceUri());
    }

    private void removeUnusedDeclaration(Element defs, String nsUri) {
        for (Element e : collect(defs)) {
            if (nsUri.equals(e.getNamespaceURI())) {
                return;
            }
            NamedNodeMap attrs = e.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                if (nsUri.equals(((Attr) attrs.item(i)).getNamespaceURI())) {
                    return;
                }
            }
        }
        List<String> decls = new ArrayList<>();
        NamedNodeMap attrs = defs.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getName().startsWith("xmlns:") && nsUri.equals(a.getValue())) {
                decls.add(a.getName());
            }
        }
        for (String d : decls) {
            defs.removeAttribute(d);
        }
    }

    private static List<Element> collect(Element root) {
        List<Element> out = new ArrayList<>();
        walk(root, out);
        return out;
    }

    private static void walk(Element e, List<Element> out) {
        out.add(e);
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE) {
                walk((Element) n, out);
            }
        }
    }
}
