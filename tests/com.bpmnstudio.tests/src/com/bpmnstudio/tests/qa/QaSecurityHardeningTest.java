package com.bpmnstudio.tests.qa;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.xml.XmlSecurity;
import com.bpmnstudio.renderer.OfflineAssetManager;
import com.bpmnstudio.renderer.RendererSecurityPolicy;

/**
 * Independent QA Suite — Section 11: Security Hardening, Offline Integrity,
 * SVG Sanitization, XML Parsing Limits, and License Watermark Compliance.
 */
public class QaSecurityHardeningTest {

    @Test
    void blocksXxeParameterEntitiesAndBillionLaughs() {
        String externalParamEntity = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE definitions [
                  <!ENTITY % remote SYSTEM "http://127.0.0.1:9999/evil.dtd">
                  %remote;
                ]>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="D1"/>
                """;
        assertThrows(IOException.class, () -> BpmnDocument.fromString(externalParamEntity),
                "External parameter entity must be rejected");

        String billionLaughs = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE lolz [
                  <!ENTITY lol "lol">
                  <!ENTITY lol2 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
                  <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
                ]>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="D1">
                  <bpmn2:process id="P1" name="&lol3;"/>
                </bpmn2:definitions>
                """;
        assertThrows(IOException.class, () -> BpmnDocument.fromString(billionLaughs),
                "Entity expansion (Billion Laughs) must be rejected");
    }

    @Test
    void enforcesXmlByteSizeAndDepthLimits() {
        byte[] oversized = new byte[1024];
        assertThrows(IOException.class, () -> XmlSecurity.parseSecurely(oversized, 512, 128),
                "XML exceeding maxBytes must be rejected");
        assertThrows(IOException.class, () -> XmlSecurity.parseSecurely(new byte[0]),
                "Empty byte array must be rejected");
        assertThrows(IOException.class, () -> XmlSecurity.parseSecurely(null),
                "Null byte array must be rejected");

        // Exact boundary: depth == 128 allowed, depth == 129 rejected
        String depth128 = buildNestedXml(128);
        assertDoesNotThrow(() -> XmlSecurity.parseSecurely(depth128.getBytes(StandardCharsets.UTF_8)),
                "Depth exactly 128 should be permitted");

        String depth129 = buildNestedXml(129);
        assertThrows(IOException.class, () -> XmlSecurity.parseSecurely(depth129.getBytes(StandardCharsets.UTF_8)),
                "Depth 129 (> DEFAULT_MAX_DEPTH=128) must be rejected");
    }

    private static String buildNestedXml(int totalDepth) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        sb.append("<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" id=\"D1\">");
        for (int i = 2; i <= totalDepth; i++) {
            sb.append("<bpmn2:subProcess id=\"sp_").append(i).append("\">");
        }
        for (int i = 2; i <= totalDepth; i++) {
            sb.append("</bpmn2:subProcess>");
        }
        sb.append("</bpmn2:definitions>");
        return sb.toString();
    }

    @Test
    void schemaValidatorNeverFetchesRemoteSchemaLocation() throws Exception {
        String withRemoteSchema = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                                   xsi:schemaLocation="http://www.omg.org/spec/BPMN/20100524/MODEL http://127.0.0.1:1/nonexistent.xsd"
                                   id="Def_Remote" targetNamespace="http://qa.example/remote">
                  <bpmn2:process id="P_Remote" isExecutable="true"/>
                </bpmn2:definitions>
                """;
        BpmnDocument doc = BpmnDocument.fromString(withRemoteSchema);
        long t0 = System.nanoTime();
        List<ValidationIssue> issues = new BpmnSchemaValidator().validate(doc);
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(elapsedMs < 3000, "Offline schema validation must not stall attempting remote fetch (" + elapsedMs + "ms)");
        assertNotNull(issues);
    }

    @Test
    void rendererSecurityPolicyBlocksHostileSchemesAndPathTraversal() throws Exception {
        Path root = Files.createTempDirectory("qa-renderer-sec-");
        Path nested = Files.createDirectories(root.resolve("sub"));
        Path safeFile = nested.resolve("asset.js");
        RendererSecurityPolicy policy = new RendererSecurityPolicy(root);

        assertTrue(policy.isAllowedLocation("about:blank"));
        assertTrue(policy.isAllowedLocation(safeFile.toUri().toString()));

        assertFalse(policy.isAllowedLocation(null));
        assertFalse(policy.isAllowedLocation("   "));
        assertFalse(policy.isAllowedLocation("http://example.com"));
        assertFalse(policy.isAllowedLocation("https://cdn.example.com/bpmn.js"));
        assertFalse(policy.isAllowedLocation("javascript:alert(1)"));
        assertFalse(policy.isAllowedLocation("data:text/html,<script>alert(1)</script>"));
        assertFalse(policy.isAllowedLocation("file:///C:/Windows/win.ini"));
        assertFalse(policy.isAllowedLocation(root.toUri().toString() + "../outside.html"));
        assertFalse(policy.isAllowedLocation("not a valid uri :::"));
    }

    /**
     * REGRESSION TEST FOR DEFECT QA-007 (High — Security):
     * XmlSecurity.sanitizeSvg only strips double-quoted javascript: URIs, leaving
     * single-quoted href='javascript:...', data:text/html URIs, and self-closing
     * <script .../> or <foreignObject .../> tags intact when tested independently!
     */
    @Test
    void qa007_sanitizeSvgMustNeutralizeSingleQuotedJavascriptDataUrisAndSelfClosingScripts() {
        String singleQuotedJs = "<svg xmlns=\"http://www.w3.org/2000/svg\"><a href='javascript:alert(1)'><rect width=\"10\" height=\"10\"/></a></svg>";
        String cleanJs = XmlSecurity.sanitizeSvg(singleQuotedJs);
        assertFalse(cleanJs.toLowerCase().contains("javascript:"),
                "QA-007 REGRESSION: Single-quoted javascript: URI survived sanitizeSvg(): " + cleanJs);

        String selfClosingScript = "<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:xlink=\"http://www.w3.org/1999/xlink\"><script xlink:href=\"https://evil.example/xss.js\"/></svg>";
        String cleanScript = XmlSecurity.sanitizeSvg(selfClosingScript);
        assertFalse(cleanScript.toLowerCase().contains("<script"),
                "QA-007 REGRESSION: Self-closing <script .../> survived sanitizeSvg(): " + cleanScript);

        String dataUri = "<svg xmlns=\"http://www.w3.org/2000/svg\"><a href=\"data:text/html;base64,PHNjcmlwdD5hbGVydCgxKTwvc2NyaXB0Pg==\"><rect width=\"10\" height=\"10\"/></a></svg>";
        String cleanData = XmlSecurity.sanitizeSvg(dataUri);
        assertFalse(cleanData.toLowerCase().contains("data:text/html"),
                "QA-007 REGRESSION: data:text/html URI survived sanitizeSvg(): " + cleanData);
    }

    @Test
    void escapeHtmlNeutralizesLabelInjection() {
        String payload = "<img src=x onerror=\"alert('xss')\"> & <script>evil()</script>";
        String escaped = XmlSecurity.escapeHtml(payload);
        assertFalse(escaped.contains("<img"));
        assertFalse(escaped.contains("<script"));
        assertTrue(escaped.contains("&lt;img"));
        assertTrue(escaped.contains("&amp;"));
        assertTrue(escaped.contains("&quot;"));
        assertTrue(escaped.contains("&#39;"));
    }

    @Test
    void offlineBundleContainsStrictCspNoCdnUrlsAndPreservesWatermark() throws Exception {
        assertTrue(OfflineAssetManager.verifyOfflineBundleIntegrity());
        Path dir = OfflineAssetManager.ensureExtractedAssets();
        String html = Files.readString(dir.resolve("index.html"), StandardCharsets.UTF_8);
        String css = Files.readString(dir.resolve("bpmn-studio-canvas.css"), StandardCharsets.UTF_8);

        assertTrue(html.contains("Content-Security-Policy"), "index.html must declare CSP");
        assertTrue(html.contains("default-src 'none'"), "CSP must default-deny");
        assertFalse(html.contains("http://") || html.contains("https://"),
                "Offline HTML must not reference external http/https URLs");
        assertFalse(css.contains(".bjs-powered-by{display:none") || css.contains(".bjs-powered-by { display: none"),
                "bpmn.io watermark must never be hidden via CSS (NFR-10)");
    }
}
