package com.bpmnstudio.core.xml;

import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/**
 * Serializes a DOM back to XML while keeping the source formatting remembered by {@link SourceFormatting}.
 *
 * <ul>
 *   <li>Attributes are written in source order, with the source quote character and whitespace.
 *       Unchanged values are written as their original raw text (entity forms preserved); changed or new
 *       values are escaped. New attributes are appended after the source ones.</li>
 *   <li>Text, CDATA, comments and processing instructions are written as parsed. Newlines are emitted in the
 *       document's newline style.</li>
 *   <li>Elements without a source record (inserted by commands) are indented: a newline plus the parent line's
 *       indentation plus one unit before each such child that has no whitespace before it, and the closing
 *       tag moved onto its own line when the parent had no element children before. Mixed-content parents
 *       and existing regions are never reformatted.</li>
 *   <li>Namespace declarations missing for prefixes used by DOM operations are added to the element.</li>
 * </ul>
 */
public final class DomWriter {

    private static final String XML_NS = "http://www.w3.org/2000/xmlns/";
    private static final String XML_PREFIX = "xml";

    private final Charset charset;
    private final CharsetEncoder encoder;
    private final SourceFormatting.DocumentSource info;
    private final String nl;
    private final String unit;
    private final StringBuilder out = new StringBuilder();

    private DomWriter(Document doc, Charset charset) {
        this.charset = charset;
        this.encoder = charset.newEncoder();
        this.info = SourceFormatting.documentSource(doc);
        this.nl = info != null && info.crlf ? "\r\n" : "\n";
        this.unit = info != null ? info.indentUnit : "  ";
    }

    /** Serializes {@code doc} to bytes in {@code charset}. */
    public static byte[] toBytes(Document doc, Charset charset) {
        DomWriter writer = new DomWriter(doc, charset);
        String xml = writer.write(doc);
        byte[] body = xml.getBytes(charset);
        if (writer.info != null && writer.info.bom && StandardCharsets.UTF_8.equals(charset)) {
            byte[] withBom = new byte[body.length + 3];
            withBom[0] = (byte) 0xEF;
            withBom[1] = (byte) 0xBB;
            withBom[2] = (byte) 0xBF;
            System.arraycopy(body, 0, withBom, 3, body.length);
            return withBom;
        }
        return body;
    }

    private String write(Document doc) {
        if (info == null) {
            out.append("<?xml version=\"1.0\" encoding=\"").append(charset.name()).append("\"?>").append(nl);
        } else if (info.declaration != null) {
            out.append(info.declaration).append(nlFromRaw(info.declarationSeparator));
        }
        boolean first = true;
        for (Node child = doc.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!first) {
                out.append(nl);
            }
            first = false;
            writeNode(child, new HashMap<>());
        }
        if (info == null) {
            out.append(nl);
        } else if (info.trailer != null) {
            out.append(nlFromRaw(info.trailer));
        }
        return out.toString();
    }

    private void writeNode(Node node, Map<String, String> scope) {
        switch (node.getNodeType()) {
            case Node.ELEMENT_NODE -> writeElement((Element) node, scope);
            case Node.TEXT_NODE -> writeText(node.getNodeValue());
            case Node.CDATA_SECTION_NODE -> {
                out.append("<![CDATA[")
                        .append(newlines(node.getNodeValue().replace("]]>", "]]]]><![CDATA[>")))
                        .append("]]>");
            }
            case Node.COMMENT_NODE -> out.append("<!--").append(newlines(node.getNodeValue())).append("-->");
            case Node.PROCESSING_INSTRUCTION_NODE -> {
                String data = node.getNodeValue();
                out.append("<?").append(node.getNodeName());
                if (data != null && !data.isEmpty()) {
                    out.append(' ').append(newlines(data));
                }
                out.append("?>");
            }
            default -> writeText(node.getTextContent());
        }
    }

    private void writeElement(Element el, Map<String, String> parentScope) {
        SourceFormatting.ElementSource src = SourceFormatting.elementSource(el);
        String lineIndent = lineIndentOfOutput();
        String name = el.getNodeName();

        Map<String, String> scope = new HashMap<>(parentScope);
        NamedNodeMap attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if ("xmlns".equals(a.getName())) {
                scope.put("", a.getValue());
            } else if (a.getName().startsWith("xmlns:")) {
                scope.put(a.getName().substring("xmlns:".length()), a.getValue());
            }
        }
        Map<String, String> extra = new LinkedHashMap<>();
        declareIfMissing(el, el.getPrefix(), el.getNamespaceURI(), scope, extra);
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getNamespaceURI() != null && a.getPrefix() != null && !XML_NS.equals(a.getNamespaceURI())) {
                declareIfMissing(el, a.getPrefix(), a.getNamespaceURI(), scope, extra);
            }
        }

        out.append('<').append(name);
        for (Attr a : orderedAttributes(attrs, src)) {
            int idx = src != null ? src.indexOf(a.getName()) : -1;
            char quote = idx >= 0 ? src.quotes[idx] : '"';
            out.append(idx >= 0 ? nlFromRaw(src.seps[idx]) : " ");
            out.append(a.getName()).append('=').append(quote);
            if (idx >= 0 && src.values[idx].equals(a.getValue())) {
                out.append(src.raws[idx]);
            } else {
                appendAttributeValue(a.getValue(), quote);
            }
            out.append(quote);
        }
        for (Map.Entry<String, String> decl : extra.entrySet()) {
            out.append(' ').append(decl.getKey()).append("=\"");
            appendAttributeValue(decl.getValue(), '"');
            out.append('"');
        }

        if (src != null) {
            out.append(nlFromRaw(src.tailSep));
        }
        if (!el.hasChildNodes()) {
            if (src != null && !src.selfClosing) {
                out.append("></").append(name).append('>');
            } else {
                out.append("/>");
            }
            return;
        }
        out.append('>');

        boolean isNew = src == null;
        boolean hadElementChildren = src != null && src.hasElementChildren;
        boolean mixed = false;
        boolean hasElementChild = false;
        for (Node child = el.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                hasElementChild = true;
            } else if ((child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE)
                    && !isWhitespace(child.getNodeValue())) {
                mixed = true;
            }
        }

        String childIndent = lineIndent + unit;
        Node last = null;
        for (Node child = el.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!mixed && child.getNodeType() == Node.ELEMENT_NODE
                    && SourceFormatting.elementSource(child) == null && !isWhitespaceText(child.getPreviousSibling())) {
                out.append(nl).append(childIndent);
            }
            writeNode(child, scope);
            last = child;
        }
        if (!mixed && hasElementChild && (isNew || !hadElementChildren) && !isWhitespaceText(last)) {
            out.append(nl).append(lineIndent);
        }
        out.append("</").append(name).append('>');
    }

    /** Adds {@code xmlns} declarations for prefixes/namespaces not in scope yet (DOM-created names). */
    private static void declareIfMissing(Element el, String prefix, String uri, Map<String, String> scope,
            Map<String, String> extra) {
        if (uri == null) {
            return;
        }
        if (prefix == null) {
            if (!uri.equals(scope.get(""))) {
                extra.put("xmlns", uri);
                scope.put("", uri);
            }
            return;
        }
        if (XML_PREFIX.equals(prefix) || uri.equals(scope.get(prefix))) {
            return;
        }
        if (!el.hasAttribute("xmlns:" + prefix)) {
            extra.put("xmlns:" + prefix, uri);
        }
        scope.put(prefix, uri);
    }

    /** Source attribute order first (only those still present), then attributes added since the load. */
    private static List<Attr> orderedAttributes(NamedNodeMap attrs, SourceFormatting.ElementSource src) {
        Map<String, Attr> rest = new LinkedHashMap<>();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            rest.put(a.getName(), a);
        }
        List<Attr> ordered = new ArrayList<>(rest.size());
        if (src != null) {
            for (String name : src.names) {
                Attr a = rest.remove(name);
                if (a != null) {
                    ordered.add(a);
                }
            }
        }
        ordered.addAll(rest.values());
        return ordered;
    }

    private void writeText(String s) {
        if (s == null) {
            return;
        }
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            switch (cp) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '\r' -> out.append("&#13;");
                case '\n' -> out.append(nl);
                default -> appendChar(cp);
            }
        }
    }

    private void appendAttributeValue(String value, char quote) {
        for (int i = 0; i < value.length(); ) {
            int cp = value.codePointAt(i);
            i += Character.charCount(cp);
            switch (cp) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '\t' -> out.append("&#9;");
                case '\n' -> out.append("&#10;");
                case '\r' -> out.append("&#13;");
                default -> {
                    if (cp == quote) {
                        out.append(quote == '"' ? "&quot;" : "&apos;");
                    } else {
                        appendChar(cp);
                    }
                }
            }
        }
    }

    private void appendChar(int cp) {
        if (cp < 0x80 || encoder.canEncode(new String(Character.toChars(cp)))) {
            out.appendCodePoint(cp);
        } else {
            out.append("&#x").append(Integer.toHexString(cp)).append(';');
        }
    }

    /** Newlines inside comments, CDATA and processing instructions follow the document newline style. */
    private String newlines(String s) {
        return s == null ? "" : s.replace("\n", nl);
    }

    /** Raw whitespace taken from the source: CRLF or LF is re-emitted in the document newline style. */
    private String nlFromRaw(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        return raw.replace("\r\n", "\n").replace("\n", nl);
    }

    private String lineIndentOfOutput() {
        int start = out.lastIndexOf("\n") + 1;
        int k = start;
        while (k < out.length() && (out.charAt(k) == ' ' || out.charAt(k) == '\t')) {
            k++;
        }
        return out.substring(start, k);
    }

    private static boolean isWhitespace(String s) {
        if (s == null) {
            return true;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!SourceFormatting.isXmlSpace(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWhitespaceText(Node node) {
        return node != null && node.getNodeType() == Node.TEXT_NODE && isWhitespace(node.getNodeValue());
    }
}
