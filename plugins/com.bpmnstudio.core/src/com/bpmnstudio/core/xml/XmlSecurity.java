package com.bpmnstudio.core.xml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * Security-hardened XML parsing, size/depth bounding, and SVG/label sanitization (NFR-08).
 */
public final class XmlSecurity {

    public static final int DEFAULT_MAX_BYTES = 25 * 1024 * 1024; // 25 MiB
    public static final int DEFAULT_MAX_DEPTH = 128;

    /** Elements that can run script, embed foreign content or animate attributes into javascript: URIs. */
    private static final Set<String> SVG_REMOVED_ELEMENTS = Set.of(
            "script", "foreignobject", "iframe", "object", "embed", "handler", "set",
            "animate", "animatemotion", "animatetransform");

    /** The only href schemes kept: same-document fragments and raster images (no svg/html payloads). */
    private static final List<String> SVG_SAFE_HREF_PREFIXES = List.of(
            "#", "data:image/png", "data:image/jpeg", "data:image/gif", "data:image/webp");

    /** Leading DOCTYPE without an internal subset, as emitted by bpmn-js SVG exports. */
    private static final Pattern LEADING_SIMPLE_DOCTYPE = Pattern.compile(
            "^\\s*(<\\?xml[^>]*\\?>\\s*)?(<!--.*?-->\\s*)*(?<doctype><!DOCTYPE[^\\[>]*>)", Pattern.DOTALL);
    private static final Pattern ANY_DOCTYPE = Pattern.compile("<!DOCTYPE", Pattern.CASE_INSENSITIVE);

    private XmlSecurity() {
    }

    public static DocumentBuilderFactory newSecureDocumentBuilderFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory;
    }

    public static TransformerFactory newSecureTransformerFactory() {
        TransformerFactory factory = TransformerFactory.newInstance();
        try {
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        } catch (Exception ignored) {
            // Some JAXP implementations throw on optional attributes when FEATURE_SECURE_PROCESSING is already set.
        }
        return factory;
    }

    public static Document parseSecurely(byte[] xmlBytes) throws IOException, SAXException, ParserConfigurationException {
        return parseSecurely(xmlBytes, DEFAULT_MAX_BYTES, DEFAULT_MAX_DEPTH);
    }

    public static Document parseSecurely(byte[] xmlBytes, int maxBytes, int maxDepth)
            throws IOException, SAXException, ParserConfigurationException {
        if (xmlBytes == null || xmlBytes.length == 0) {
            throw new IOException("BPMN XML content is empty.");
        }
        if (xmlBytes.length > maxBytes) {
            throw new IOException("BPMN XML exceeds maximum allowed size of " + maxBytes + " bytes.");
        }

        DocumentBuilder builder = newSecureDocumentBuilderFactory().newDocumentBuilder();
        builder.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException exception) {
                // ignore non-fatal parser warnings
            }

            @Override
            public void error(SAXParseException exception) throws SAXException {
                throw exception;
            }

            @Override
            public void fatalError(SAXParseException exception) throws SAXException {
                throw exception;
            }
        });

        Document doc = builder.parse(new ByteArrayInputStream(xmlBytes));
        enforceMaxDepth(doc.getDocumentElement(), 1, maxDepth);
        return doc;
    }

    private static void enforceMaxDepth(Node node, int currentDepth, int maxDepth) throws IOException {
        if (node == null) {
            return;
        }
        if (currentDepth > maxDepth) {
            throw new IOException("BPMN XML nesting depth exceeds security limit of " + maxDepth + " levels.");
        }
        Node child = node.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                enforceMaxDepth(child, currentDepth + 1, maxDepth);
            }
            child = child.getNextSibling();
        }
    }

    /**
     * Sanitizes exported SVG (NFR-08) by parsing it and walking the DOM: script-capable elements are removed,
     * as are on* attributes, href values outside an allowlist, and style values that carry javascript:
     * or expression(. A DOM walk is used instead of regexes so quoting and self-closing syntax cannot bypass it.
     *
     * @throws IllegalArgumentException if the SVG cannot be parsed or still contains a DOCTYPE with an
     *                                  internal subset
     */
    public static String sanitizeSvg(String rawSvg) {
        if (rawSvg == null) {
            return "";
        }
        // bpmn-js exports start with a plain DOCTYPE that carries no entities; the secure parser rejects any DOCTYPE.
        String source = rawSvg;
        Matcher leadingDoctype = LEADING_SIMPLE_DOCTYPE.matcher(rawSvg);
        if (leadingDoctype.find()) {
            source = rawSvg.substring(0, leadingDoctype.start("doctype"))
                    + rawSvg.substring(leadingDoctype.end("doctype"));
        }
        if (ANY_DOCTYPE.matcher(source).find()) {
            throw new IllegalArgumentException("SVG contains a DOCTYPE declaration, which is not allowed.");
        }
        try {
            Document doc = parseSecurely(source.getBytes(StandardCharsets.UTF_8));
            sanitizeSvgElement(doc.getDocumentElement());
            Transformer transformer = newSecureTransformerFactory().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
            StringWriter out = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(out));
            return out.toString();
        } catch (Exception e) {
            throw new IllegalArgumentException("SVG could not be sanitized: " + e.getMessage(), e);
        }
    }

    private static void sanitizeSvgElement(Element element) {
        NamedNodeMap attributes = element.getAttributes();
        for (int i = attributes.getLength() - 1; i >= 0; i--) {
            Attr attr = (Attr) attributes.item(i);
            if (isUnsafeSvgAttribute(attr)) {
                element.removeAttributeNode(attr);
            }
        }
        Node child = element.getFirstChild();
        while (child != null) {
            Node next = child.getNextSibling();
            if (child instanceof Element childElement) {
                if (SVG_REMOVED_ELEMENTS.contains(localNameLower(childElement.getLocalName(), childElement.getTagName()))) {
                    element.removeChild(child);
                } else {
                    sanitizeSvgElement(childElement);
                }
            }
            child = next;
        }
    }

    private static boolean isUnsafeSvgAttribute(Attr attr) {
        String name = localNameLower(attr.getLocalName(), attr.getName());
        if (name.startsWith("on")) {
            return true;
        }
        if ("href".equals(name)) {
            // Strip whitespace and control characters first so "java\tscript:" style tricks normalise to the same value.
            String value = attr.getValue().replaceAll("[\\s\\p{Cntrl}]", "").toLowerCase(Locale.ROOT);
            return SVG_SAFE_HREF_PREFIXES.stream().noneMatch(value::startsWith);
        }
        if ("style".equals(name)) {
            String value = attr.getValue().toLowerCase(Locale.ROOT);
            return value.contains("javascript:") || value.contains("expression(");
        }
        return false;
    }

    private static String localNameLower(String localName, String qualifiedName) {
        String name = localName != null ? localName : qualifiedName;
        int colon = name.indexOf(':');
        return (colon >= 0 ? name.substring(colon + 1) : name).toLowerCase(Locale.ROOT);
    }

    /**
     * Escapes text safely for display in HTML/XML overlays or tooltips.
     */
    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
