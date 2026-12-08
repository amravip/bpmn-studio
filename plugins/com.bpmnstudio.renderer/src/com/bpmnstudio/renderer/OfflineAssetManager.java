package com.bpmnstudio.renderer;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * Manages offline extraction and verification of bundled bpmn-js assets (NFR-07, NFR-10).
 */
public final class OfflineAssetManager {

    public static final String[] REQUIRED_ASSETS = {
            "index.html",
            "bpmn-studio-canvas.js",
            "bpmn-studio-canvas.css"
    };

    private static Path sharedAssetDir;

    private OfflineAssetManager() {
    }

    public static synchronized Path ensureExtractedAssets() throws IOException {
        if (sharedAssetDir != null && Files.exists(sharedAssetDir.resolve("index.html"))) {
            return sharedAssetDir;
        }
        Path tempDir = Files.createTempDirectory("bpmn-studio-renderer-");
        tempDir.toFile().deleteOnExit();

        Bundle bundle = FrameworkUtil.getBundle(OfflineAssetManager.class);
        for (String asset : REQUIRED_ASSETS) {
            Path target = tempDir.resolve(asset);
            try (InputStream in = openAssetStream(bundle, "web/dist/" + asset)) {
                if (in == null) {
                    throw new IOException("Missing bundled offline renderer asset: web/dist/" + asset);
                }
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                target.toFile().deleteOnExit();
            }
        }
        sharedAssetDir = tempDir;
        return sharedAssetDir;
    }

    private static InputStream openAssetStream(Bundle bundle, String resourcePath) throws IOException {
        if (bundle != null) {
            URL entry = bundle.getEntry(resourcePath);
            if (entry != null) {
                return entry.openStream();
            }
        }
        InputStream cp = OfflineAssetManager.class.getClassLoader().getResourceAsStream(resourcePath);
        if (cp != null) {
            return cp;
        }
        Path localDevPath = Path.of(resourcePath);
        if (Files.exists(localDevPath)) {
            return Files.newInputStream(localDevPath);
        }
        return null;
    }

    /**
     * Verifies that bundled assets exist and preserve the required bpmn.io watermark (NFR-10).
     */
    public static boolean verifyOfflineBundleIntegrity() throws IOException {
        Path dir = ensureExtractedAssets();
        for (String asset : REQUIRED_ASSETS) {
            if (!Files.exists(dir.resolve(asset))) {
                return false;
            }
        }
        String html = Files.readString(dir.resolve("index.html"), StandardCharsets.UTF_8);
        String js = Files.readString(dir.resolve("bpmn-studio-canvas.js"), StandardCharsets.UTF_8);
        return html.contains("Content-Security-Policy")
                && js.contains("bjs-powered-by")
                && js.contains("bpmn.io");
    }
}
