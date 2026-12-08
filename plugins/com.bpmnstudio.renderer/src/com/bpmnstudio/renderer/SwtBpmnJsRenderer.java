package com.bpmnstudio.renderer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.browser.LocationEvent;
import org.eclipse.swt.browser.LocationListener;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * SWT Browser-backed {@link IBpmnRenderer} running offline bundled bpmn-js (ADR-001).
 */
public final class SwtBpmnJsRenderer implements IBpmnRenderer {

    private Browser browser;
    private BrowserFunction bridgeFunction;
    private Listener listener;
    private boolean ready;
    private String pendingXml;
    private boolean pendingReadOnly;
    private String pendingReadOnlyReason;
    private boolean pendingDarkTheme;
    private boolean pendingGridVisible = true;
    private Consumer<byte[]> pendingPngCallback;
    private Consumer<String> pendingSvgCallback;

    @Override
    public void createControl(Composite parent, Listener listener) {
        this.listener = listener;
        parent.setLayout(new FillLayout());
        try {
            Path assetDir = OfflineAssetManager.ensureExtractedAssets();
            RendererSecurityPolicy securityPolicy = new RendererSecurityPolicy(assetDir);

            browser = new Browser(parent, SWT.NONE);
            browser.addLocationListener(new LocationListener() {
                @Override
                public void changing(LocationEvent event) {
                    if (!securityPolicy.isAllowedLocation(event.location)) {
                        event.doit = false;
                    }
                }

                @Override
                public void changed(LocationEvent event) {
                    // no-op
                }
            });

            bridgeFunction = new BrowserFunction(browser, "bpmnStudioBridge") {
                @Override
                public Object function(Object[] arguments) {
                    if (arguments != null && arguments.length >= 1) {
                        String eventType = String.valueOf(arguments[0]);
                        String payload = arguments.length >= 2 && arguments[1] != null ? String.valueOf(arguments[1]) : "{}";
                        handleBridgeEvent(eventType, payload);
                    }
                    return null;
                }
            };

            browser.setUrl(assetDir.resolve("index.html").toUri().toString());
        } catch (Throwable t) {
            Label fallback = new Label(parent, SWT.WRAP);
            fallback.setText("Unable to initialize embedded BPMN diagram canvas: " + t.getMessage()
                    + "\nUse the XML Source tab to inspect or edit this BPMN 2.0 file.");
            if (listener != null) {
                listener.onRendererError("Embedded SWT Browser unavailable: " + t.getMessage());
            }
        }
    }

    private void handleBridgeEvent(String eventType, String payload) {
        if ("ready".equals(eventType)) {
            ready = true;
            setDarkTheme(pendingDarkTheme);
            setGridVisible(pendingGridVisible);
            setReadOnly(pendingReadOnly, pendingReadOnlyReason);
            if (pendingXml != null) {
                loadXml(pendingXml);
                pendingXml = null;
            }
            if (listener != null) {
                listener.onRendererReady();
            }
        } else if ("diagramChanged".equals(eventType)) {
            String xml = extractJsonStringField(payload, "xml");
            if (xml != null && listener != null) {
                listener.onDiagramXmlChanged(xml);
            }
        } else if ("selectionChanged".equals(eventType)) {
            if (listener != null) {
                listener.onSelectionChanged(parseSelectionElements(payload));
            }
        } else if ("pngExported".equals(eventType)) {
            String dataUrl = extractJsonStringField(payload, "dataUrl");
            Consumer<byte[]> cb = pendingPngCallback;
            pendingPngCallback = null;
            if (cb != null && dataUrl != null && dataUrl.contains(",")) {
                String base64 = dataUrl.substring(dataUrl.indexOf(',') + 1);
                cb.accept(Base64.getDecoder().decode(base64));
            }
        } else if ("svgExported".equals(eventType)) {
            handleSvgExported(extractJsonStringField(payload, "svg"));
        } else if ("customTaskCreated".equals(eventType)) {
            String id = extractJsonStringField(payload, "id");
            if (id != null && listener != null) {
                listener.onCustomTaskCreated(id);
            }
        } else if ("error".equals(eventType)) {
            String msg = extractJsonStringField(payload, "message");
            // A failed export must not leave its callback waiting; the error below is shown to the user instead.
            pendingSvgCallback = null;
            pendingPngCallback = null;
            if (listener != null) {
                listener.onRendererError(msg != null ? msg : payload);
            }
        }
    }

    private void handleSvgExported(String svg) {
        Consumer<String> cb = pendingSvgCallback;
        pendingSvgCallback = null;
        if (cb == null) {
            return;
        }
        if (svg == null || svg.isBlank()) {
            reportRendererError("SVG export returned no content.");
            return;
        }
        String sanitized;
        try {
            sanitized = XmlSecurity.sanitizeSvg(svg);
        } catch (RuntimeException ex) {
            reportRendererError("SVG export was rejected by sanitization: " + ex.getMessage());
            return;
        }
        cb.accept(sanitized);
    }

    @Override
    public void loadXml(String xml) {
        loadXml(xml, false);
    }

    @Override
    public void loadXml(String xml, boolean keepViewport) {
        if (browser == null || browser.isDisposed()) {
            return;
        }
        if (!ready) {
            pendingXml = xml;
            return;
        }
        String options = keepViewport ? ", {keepViewport:true}" : "";
        browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.importXml(" + toJsString(xml) + options + ");");
    }

    @Override
    public void selectElement(String elementId) {
        if (isUsable() && elementId != null) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.selectElement(" + toJsString(elementId) + ");");
        }
    }

    @Override
    public void setValidationMarkers(List<ValidationIssue> issues) {
        if (!isUsable()) {
            return;
        }
        StringBuilder json = new StringBuilder("[");
        if (issues != null) {
            boolean first = true;
            for (ValidationIssue issue : issues) {
                if (issue.elementId() == null || issue.elementId().isBlank()) {
                    continue;
                }
                if (!first) {
                    json.append(',');
                }
                first = false;
                json.append("{\"elementId\":").append(toJsString(issue.elementId()))
                        .append(",\"severity\":").append(toJsString(issue.severity().name()))
                        .append(",\"message\":").append(toJsString(issue.message()))
                        .append('}');
            }
        }
        json.append(']');
        browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.setMarkers(" + json + ");");
    }

    @Override
    public void setReadOnly(boolean readOnly, String reason) {
        this.pendingReadOnly = readOnly;
        this.pendingReadOnlyReason = reason;
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.setReadOnly("
                    + readOnly + ", " + toJsString(reason != null ? reason : "") + ");");
        }
    }

    @Override
    public void setGridVisible(boolean visible) {
        this.pendingGridVisible = visible;
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.setGridVisible(" + visible + ");");
        }
    }

    @Override
    public void setDarkTheme(boolean dark) {
        this.pendingDarkTheme = dark;
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.setTheme("
                    + toJsString(dark ? "dark" : "light") + ");");
        }
    }

    @Override
    public void zoom(String action) {
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.zoom(" + toJsString(action) + ");");
        }
    }

    @Override
    public void undo() {
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.undo();");
        }
    }

    @Override
    public void redo() {
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.redo();");
        }
    }

    @Override
    public void addCustomTask(String bpmnLocalName, String label) {
        if (isUsable()) {
            browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.addCustomTask("
                    + toJsString(bpmnLocalName) + ", " + toJsString(label) + ");");
        }
    }

    @Override
    public void requestSvgExport(Consumer<String> onSvgReady) {
        if (!isUsable()) {
            reportRendererError("The diagram canvas is not ready, so the SVG export was not written.");
            return;
        }
        if (pendingSvgCallback != null) {
            reportRendererError("An SVG export is already in progress.");
            return;
        }
        this.pendingSvgCallback = onSvgReady;
        browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.exportSvg();");
    }

    private void reportRendererError(String message) {
        if (listener != null) {
            listener.onRendererError(message);
        }
    }

    @Override
    public void requestPngExport(Consumer<byte[]> onPngReady) {
        if (!isUsable()) {
            return;
        }
        this.pendingPngCallback = onPngReady;
        browser.execute("window.BpmnStudioHost && window.BpmnStudioHost.exportPng();");
    }

    @Override
    public void dispose() {
        if (bridgeFunction != null && !bridgeFunction.isDisposed()) {
            bridgeFunction.dispose();
        }
        if (browser != null && !browser.isDisposed()) {
            browser.dispose();
        }
        ready = false;
    }

    private boolean isUsable() {
        return ready && browser != null && !browser.isDisposed();
    }

    static String toJsString(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\u2028' -> sb.append("\\u2028");
                case '\u2029' -> sb.append("\\u2029");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static String extractJsonStringField(String json, String field) {
        String key = "\"" + field + "\":\"";
        int start = json.indexOf(key);
        if (start < 0) {
            return null;
        }
        int i = start + key.length();
        StringBuilder sb = new StringBuilder();
        while (i < json.length()) {
            char c = json.charAt(i++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && i < json.length()) {
                char esc = json.charAt(i++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (i + 4 <= json.length()) {
                            sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(esc);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static List<SelectedElement> parseSelectionElements(String json) {
        List<SelectedElement> list = new ArrayList<>();
        int idx = 0;
        while ((idx = json.indexOf("{\"id\":", idx)) >= 0) {
            int end = json.indexOf('}', idx);
            if (end < 0) {
                break;
            }
            String obj = json.substring(idx, end + 1);
            String id = extractJsonStringField(obj, "id");
            String type = extractJsonStringField(obj, "type");
            String name = extractJsonStringField(obj, "name");
            if (id != null) {
                list.add(new SelectedElement(id, type != null ? type : "", name != null ? name : ""));
            }
            idx = end + 1;
        }
        return list;
    }
}
