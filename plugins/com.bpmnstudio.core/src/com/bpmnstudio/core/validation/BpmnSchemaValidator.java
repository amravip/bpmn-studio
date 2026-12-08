package com.bpmnstudio.core.validation;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Offline OMG BPMN 2.0.2 XSD schema validator (FR-06, NFR-07, NFR-08).
 *
 * <p>Uses locally bundled OMG BPMN 2.0.2 schemas ({@code BPMN20.xsd}, {@code Semantic.xsd},
 * {@code BPMNDI.xsd}, {@code DC.xsd}, {@code DI.xsd}) and strictly forbids network/external schema fetching.
 */
public final class BpmnSchemaValidator implements IBpmnValidator {

    private static final Set<String> ALLOWED_LOCAL_SCHEMAS = Set.of(
            "BPMN20.xsd",
            "Semantic.xsd",
            "BPMNDI.xsd",
            "DC.xsd",
            "DI.xsd"
    );

    private static volatile Schema cachedSchema;

    @Override
    public List<ValidationIssue> validate(BpmnDocument document) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (document == null) {
            return issues;
        }
        try {
            Schema schema = getOrCompileSchema();
            Validator validator = schema.newValidator();
            try {
                validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            } catch (Exception ignored) {
                // optional properties on some JAXP providers
            }

            validator.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                    issues.add(ValidationIssue.warning(
                            "core.xsd.warning",
                            ValidationCategory.BPMN_SCHEMA,
                            null,
                            formatSaxMessage(e)));
                }

                @Override
                public void error(SAXParseException e) {
                    issues.add(ValidationIssue.error(
                            "core.xsd.schemaViolation",
                            ValidationCategory.BPMN_SCHEMA,
                            null,
                            formatSaxMessage(e)));
                }

                @Override
                public void fatalError(SAXParseException e) {
                    issues.add(ValidationIssue.error(
                            "core.xsd.fatalError",
                            ValidationCategory.XML_WELL_FORMEDNESS,
                            null,
                            formatSaxMessage(e)));
                }
            });

            byte[] bytes = document.toBytes();
            validator.validate(new StreamSource(new ByteArrayInputStream(bytes)));
        } catch (Exception e) {
            issues.add(ValidationIssue.warning(
                    "core.xsd.validatorUnavailable",
                    ValidationCategory.BPMN_SCHEMA,
                    null,
                    "BPMN 2.0.2 XSD schema check encountered an error: " + e.getMessage()));
        }
        return issues;
    }

    private static String formatSaxMessage(SAXParseException e) {
        int line = e.getLineNumber();
        int col = e.getColumnNumber();
        String loc = (line > 0) ? ("Line " + line + (col > 0 ? ":" + col : "") + " - ") : "";
        return "BPMN 2.0 XSD: " + loc + e.getMessage();
    }

    private static Schema getOrCompileSchema() throws SAXException, IOException {
        if (cachedSchema != null) {
            return cachedSchema;
        }
        synchronized (BpmnSchemaValidator.class) {
            if (cachedSchema != null) {
                return cachedSchema;
            }
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            try {
                factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            } catch (Exception ignored) {
                // handled by custom offline LSResourceResolver below
            }
            factory.setResourceResolver(new OfflineBundledSchemaResolver());
            try (InputStream rootXsd = openBundledSchema("BPMN20.xsd")) {
                if (rootXsd == null) {
                    throw new IOException("Bundled OMG schema schemas/BPMN20.xsd not found in com.bpmnstudio.core.");
                }
                cachedSchema = factory.newSchema(new StreamSource(rootXsd, "BPMN20.xsd"));
            }
            return cachedSchema;
        }
    }

    private static InputStream openBundledSchema(String fileName) throws IOException {
        if (!ALLOWED_LOCAL_SCHEMAS.contains(fileName)) {
            return null;
        }
        String path = "schemas/" + fileName;
        Bundle bundle = FrameworkUtil.getBundle(BpmnSchemaValidator.class);
        if (bundle != null) {
            URL entry = bundle.getEntry(path);
            if (entry != null) {
                return entry.openStream();
            }
        }
        InputStream cp = BpmnSchemaValidator.class.getClassLoader().getResourceAsStream(path);
        if (cp != null) {
            return cp;
        }
        java.nio.file.Path local = java.nio.file.Path.of(path);
        if (java.nio.file.Files.exists(local)) {
            return java.nio.file.Files.newInputStream(local);
        }
        return null;
    }

    private static final class OfflineBundledSchemaResolver implements LSResourceResolver {
        @Override
        public LSInput resolveResource(String type, String namespaceURI, String publicId, String systemId, String baseURI) {
            if (systemId == null) {
                return null;
            }
            String fileName = systemId.contains("/") ? systemId.substring(systemId.lastIndexOf('/') + 1) : systemId;
            if (!ALLOWED_LOCAL_SCHEMAS.contains(fileName)) {
                // Strictly refuse any untrusted or external schema URI (NFR-08)
                return null;
            }
            try {
                InputStream in = openBundledSchema(fileName);
                if (in == null) {
                    return null;
                }
                return new SimpleLsInput(publicId, fileName, in);
            } catch (IOException e) {
                return null;
            }
        }
    }

    private static final class SimpleLsInput implements LSInput {
        private final String publicId;
        private final String systemId;
        private final InputStream byteStream;

        SimpleLsInput(String publicId, String systemId, InputStream byteStream) {
            this.publicId = publicId;
            this.systemId = systemId;
            this.byteStream = byteStream;
        }

        @Override public Reader getCharacterStream() { return null; }
        @Override public void setCharacterStream(Reader characterStream) {}
        @Override public InputStream getByteStream() { return byteStream; }
        @Override public void setByteStream(InputStream byteStream) {}
        @Override public String getStringData() { return null; }
        @Override public void setStringData(String stringData) {}
        @Override public String getSystemId() { return systemId; }
        @Override public void setSystemId(String systemId) {}
        @Override public String getPublicId() { return publicId; }
        @Override public void setPublicId(String publicId) {}
        @Override public String getBaseURI() { return null; }
        @Override public void setBaseURI(String baseURI) {}
        @Override public String getEncoding() { return "UTF-8"; }
        @Override public void setEncoding(String encoding) {}
        @Override public boolean getCertifiedText() { return false; }
        @Override public void setCertifiedText(boolean certifiedText) {}
    }
}
