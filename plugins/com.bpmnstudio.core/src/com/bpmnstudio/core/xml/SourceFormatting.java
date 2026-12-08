package com.bpmnstudio.core.xml;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.UserDataHandler;

/**
 * Formatting memory captured from the original source bytes so that a save changes only what was edited
 * (minimal, git-friendly diffs; ADR-003).
 *
 * <p>The DOM alone loses attribute order (Xerces keeps attributes sorted by name), quote characters,
 * multi-line start tags, self-closing style, the XML declaration and the newline style. {@link #capture}
 * runs a small scanner over the already securely parsed text and attaches the remembered details to the
 * DOM: one {@link ElementSource} per element (matched by document order and verified by name) and one
 * {@link DocumentSource} per document. The scanner never resolves entities or DTDs; it only reads
 * markup that the hardened parser has already accepted.
 *
 * <p>Element records are copied on {@code cloneNode} and {@code importNode} through a
 * {@link UserDataHandler}, so undo/redo snapshots keep their formatting.
 */
public final class SourceFormatting {

    static final String ELEMENT_KEY = "com.bpmnstudio.core.xml.SourceFormatting.element";
    static final String DOCUMENT_KEY = "com.bpmnstudio.core.xml.SourceFormatting.document";

    private static final UserDataHandler COPY_ON_CLONE = new UserDataHandler() {
        @Override
        public void handle(short operation, String key, Object data, Node source, Node destination) {
            if (destination != null && (operation == UserDataHandler.NODE_CLONED
                    || operation == UserDataHandler.NODE_IMPORTED)) {
                destination.setUserData(key, data, this);
            }
        }
    };

    private SourceFormatting() {
    }

    /** Formatting of one start tag as it appeared in the source. Immutable. */
    static final class ElementSource {
        final String[] names;
        final String[] seps;
        final char[] quotes;
        final String[] raws;
        final String[] values;
        final String tailSep;
        final boolean selfClosing;
        final boolean hasElementChildren;

        private ElementSource(Tag tag, String[] values) {
            this.names = tag.names.toArray(new String[0]);
            this.seps = tag.seps.toArray(new String[0]);
            this.raws = tag.raws.toArray(new String[0]);
            this.values = values;
            this.quotes = new char[tag.quotes.size()];
            for (int i = 0; i < quotes.length; i++) {
                quotes[i] = tag.quotes.get(i);
            }
            this.tailSep = tag.tailSep;
            this.selfClosing = tag.selfClosing;
            this.hasElementChildren = tag.hasElementChildren;
        }

        int indexOf(String qualifiedName) {
            for (int i = 0; i < names.length; i++) {
                if (names[i].equals(qualifiedName)) {
                    return i;
                }
            }
            return -1;
        }
    }

    /** Document-level formatting: declaration, newline style, indentation unit, BOM and trailing whitespace. */
    static final class DocumentSource {
        final String declaration;
        final String declarationSeparator;
        final boolean crlf;
        final String indentUnit;
        final boolean bom;
        final String trailer;

        private DocumentSource(String declaration, String declarationSeparator, boolean crlf, String indentUnit,
                boolean bom, String trailer) {
            this.declaration = declaration;
            this.declarationSeparator = declarationSeparator;
            this.crlf = crlf;
            this.indentUnit = indentUnit;
            this.bom = bom;
            this.trailer = trailer;
        }
    }

    /**
     * Captures the formatting of {@code raw} (the bytes {@code doc} was parsed from) onto {@code doc}
     * and its elements. Silently captures nothing if the scan and the DOM disagree, in which case the
     * writer falls back to canonical formatting.
     */
    public static void capture(Document doc, byte[] raw, Charset charset) {
        if (doc == null || raw == null || raw.length == 0) {
            return;
        }
        Charset cs = charset != null ? charset : StandardCharsets.UTF_8;
        boolean bom = cs.equals(StandardCharsets.UTF_8) && raw.length >= 3
                && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF;
        String text = new String(raw, cs);
        if (!text.isEmpty() && text.charAt(0) == '﻿') {
            text = text.substring(1);
        }
        Scan scan = scan(text);
        if (scan == null) {
            return;
        }

        int crlfCount = 0;
        int lfCount = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lfCount++;
                if (i > 0 && text.charAt(i - 1) == '\r') {
                    crlfCount++;
                }
            }
        }
        boolean crlf = crlfCount > 0 && crlfCount * 2 >= lfCount;
        doc.setUserData(DOCUMENT_KEY, new DocumentSource(scan.declaration, scan.declarationSeparator, crlf,
                indentUnit(text), bom, scan.trailer), null);

        NodeList nodes = doc.getElementsByTagName("*");
        if (nodes.getLength() != scan.tags.size()) {
            return;
        }
        List<ElementSource> sources = new ArrayList<>();
        for (int k = 0; k < scan.tags.size(); k++) {
            Element el = (Element) nodes.item(k);
            Tag tag = scan.tags.get(k);
            if (!el.getNodeName().equals(tag.name)) {
                return;
            }
            String[] values = new String[tag.names.size()];
            for (int j = 0; j < values.length; j++) {
                Attr attr = el.getAttributeNode(tag.names.get(j));
                if (attr == null) {
                    return;
                }
                values[j] = attr.getValue();
            }
            sources.add(new ElementSource(tag, values));
        }
        for (int k = 0; k < sources.size(); k++) {
            nodes.item(k).setUserData(ELEMENT_KEY, sources.get(k), COPY_ON_CLONE);
        }
    }

    /** Copies the remembered formatting of {@code from} onto {@code to} (used when a merge rebuilds nodes). */
    public static void copyElementSource(Element from, Element to) {
        if (from == null || to == null) {
            return;
        }
        Object source = from.getUserData(ELEMENT_KEY);
        if (source != null) {
            to.setUserData(ELEMENT_KEY, source, COPY_ON_CLONE);
        }
    }

    /** Copies document-level formatting from {@code from} onto {@code to}. */
    public static void copyDocumentSource(Document from, Document to) {
        if (from == null || to == null) {
            return;
        }
        Object source = from.getUserData(DOCUMENT_KEY);
        if (source != null) {
            to.setUserData(DOCUMENT_KEY, source, null);
        }
    }

    static ElementSource elementSource(Node node) {
        Object source = node.getUserData(ELEMENT_KEY);
        return source instanceof ElementSource es ? es : null;
    }

    static DocumentSource documentSource(Document doc) {
        Object source = doc.getUserData(DOCUMENT_KEY);
        return source instanceof DocumentSource ds ? ds : null;
    }

    /** Indentation unit of the first-level element lines: a tab, N spaces (N = 1..8) or 2 spaces by default. */
    static String indentUnit(String text) {
        int minSpaces = Integer.MAX_VALUE;
        int tabLines = 0;
        int spaceLines = 0;
        int start = 0;
        while (start <= text.length()) {
            int end = text.indexOf('\n', start);
            if (end < 0) {
                end = text.length();
            }
            int k = start;
            while (k < end && (text.charAt(k) == ' ' || text.charAt(k) == '\t')) {
                k++;
            }
            if (k > start && k < end && text.charAt(k) == '<') {
                String lead = text.substring(start, k);
                if (lead.indexOf('\t') >= 0) {
                    tabLines++;
                } else {
                    spaceLines++;
                    minSpaces = Math.min(minSpaces, lead.length());
                }
            }
            start = end + 1;
        }
        if (tabLines > spaceLines) {
            return "\t";
        }
        if (spaceLines > 0 && minSpaces >= 1 && minSpaces <= 8) {
            return " ".repeat(minSpaces);
        }
        return "  ";
    }

    static boolean isXmlSpace(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    // ---------------------------------------------------------------- scanner

    private static final class Tag {
        final String name;
        final List<String> names = new ArrayList<>();
        final List<String> seps = new ArrayList<>();
        final List<String> raws = new ArrayList<>();
        final List<Character> quotes = new ArrayList<>();
        String tailSep = "";
        boolean selfClosing;
        boolean hasElementChildren;
        int end;

        Tag(String name) {
            this.name = name;
        }
    }

    private static final class Scan {
        final List<Tag> tags = new ArrayList<>();
        String declaration;
        String declarationSeparator;
        String trailer;
    }

    /** Returns null for anything it does not fully understand; the caller then records nothing. */
    private static Scan scan(String s) {
        Scan scan = new Scan();
        int n = s.length();
        int i = 0;
        if (s.startsWith("<?xml") && n > 5 && isXmlSpace(s.charAt(5))) {
            int end = s.indexOf("?>");
            if (end < 0) {
                return null;
            }
            scan.declaration = s.substring(0, end + 2);
            i = end + 2;
            int j = i;
            while (j < n && isXmlSpace(s.charAt(j))) {
                j++;
            }
            scan.declarationSeparator = s.substring(i, j);
            i = j;
        }
        Deque<Tag> open = new ArrayDeque<>();
        int rootEnd = -1;
        while (true) {
            int lt = s.indexOf('<', i);
            if (lt < 0) {
                break;
            }
            i = lt;
            if (i + 1 >= n) {
                return null;
            }
            if (s.startsWith("<!--", i)) {
                int e = s.indexOf("-->", i + 4);
                if (e < 0) {
                    return null;
                }
                i = e + 3;
            } else if (s.startsWith("<![CDATA[", i)) {
                int e = s.indexOf("]]>", i + 9);
                if (e < 0) {
                    return null;
                }
                i = e + 3;
            } else if (s.startsWith("<?", i)) {
                int e = s.indexOf("?>", i + 2);
                if (e < 0) {
                    return null;
                }
                i = e + 2;
            } else if (s.startsWith("</", i)) {
                int e = s.indexOf('>', i);
                if (e < 0 || open.isEmpty()) {
                    return null;
                }
                open.pop();
                i = e + 1;
                if (open.isEmpty()) {
                    rootEnd = i;
                }
            } else if (s.charAt(i + 1) == '!') {
                return null;
            } else {
                Tag tag = parseStartTag(s, i);
                if (tag == null) {
                    return null;
                }
                if (!open.isEmpty()) {
                    open.peek().hasElementChildren = true;
                }
                scan.tags.add(tag);
                if (tag.selfClosing) {
                    if (open.isEmpty()) {
                        rootEnd = tag.end;
                    }
                } else {
                    open.push(tag);
                }
                i = tag.end;
            }
        }
        if (!open.isEmpty() || rootEnd < 0) {
            return null;
        }
        String after = s.substring(rootEnd);
        boolean blank = true;
        for (int k = 0; k < after.length() && blank; k++) {
            blank = isXmlSpace(after.charAt(k));
        }
        scan.trailer = blank ? after : "";
        return scan;
    }

    private static Tag parseStartTag(String s, int start) {
        int n = s.length();
        int p = start + 1;
        int nameStart = p;
        while (p < n && !isXmlSpace(s.charAt(p)) && s.charAt(p) != '/' && s.charAt(p) != '>') {
            p++;
        }
        if (p == nameStart) {
            return null;
        }
        Tag tag = new Tag(s.substring(nameStart, p));
        while (true) {
            int ws = p;
            while (p < n && isXmlSpace(s.charAt(p))) {
                p++;
            }
            if (p >= n) {
                return null;
            }
            char c = s.charAt(p);
            if (c == '>') {
                tag.tailSep = s.substring(ws, p);
                p++;
                break;
            }
            if (c == '/') {
                if (p + 1 < n && s.charAt(p + 1) == '>') {
                    tag.tailSep = s.substring(ws, p);
                    tag.selfClosing = true;
                    p += 2;
                    break;
                }
                return null;
            }
            if (p == ws) {
                return null;
            }
            int attrStart = p;
            while (p < n && s.charAt(p) != '=' && !isXmlSpace(s.charAt(p))) {
                p++;
            }
            if (p == attrStart) {
                return null;
            }
            String attrName = s.substring(attrStart, p);
            while (p < n && isXmlSpace(s.charAt(p))) {
                p++;
            }
            if (p >= n || s.charAt(p) != '=') {
                return null;
            }
            p++;
            while (p < n && isXmlSpace(s.charAt(p))) {
                p++;
            }
            if (p >= n) {
                return null;
            }
            char quote = s.charAt(p);
            if (quote != '"' && quote != '\'') {
                return null;
            }
            int valueStart = p + 1;
            int valueEnd = s.indexOf(quote, valueStart);
            if (valueEnd < 0) {
                return null;
            }
            tag.names.add(attrName);
            tag.seps.add(s.substring(ws, attrStart));
            tag.quotes.add(quote);
            tag.raws.add(s.substring(valueStart, valueEnd));
            p = valueEnd + 1;
        }
        tag.end = p;
        return tag;
    }
}
