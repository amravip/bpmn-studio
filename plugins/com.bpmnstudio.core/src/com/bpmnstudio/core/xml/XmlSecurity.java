package com.bpmnstudio.core.xml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerFactory;

import org.w3c.dom.Document;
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

    private static final Pattern SCRIPT_TAG = Pattern.compile("(?is)<script\\b[^>]*>.*?</script>");
    private static final Pattern FOREIGN_OBJECT_TAG = Pattern.compile("(?is)<foreignObject\\b[^>]*>.*?</foreignObject>");
    private static final Pattern EVENT_HANDLER_ATTR = Pattern.compile("(?i)\\s+on[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)");
    private static final Pattern JS_URI = Pattern.compile("(?i)(href|xlink:href)\\s*=\\s*\"\\s*javascript:[^\"]*\"");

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
     * Sanitizes exported SVG by removing script blocks, foreignObject elements,
     * inline JS event handlers, and javascript: URIs (NFR-08).
     */
    public static String sanitizeSvg(String rawSvg) {
        if (rawSvg == null) {
            return "";
        }
        String sanitized = SCRIPT_TAG.matcher(rawSvg).replaceAll("");
        sanitized = FOREIGN_OBJECT_TAG.matcher(sanitized).replaceAll("");
        sanitized = EVENT_HANDLER_ATTR.matcher(sanitized).replaceAll("");
        sanitized = JS_URI.matcher(sanitized).replaceAll("$1=\"#\"");
        return sanitized;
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
