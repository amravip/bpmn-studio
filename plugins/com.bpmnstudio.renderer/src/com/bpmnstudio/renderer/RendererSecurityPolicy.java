package com.bpmnstudio.renderer;

import java.net.URI;
import java.nio.file.Path;

/**
 * Enforces strict local-only browser navigation inside the embedded renderer (NFR-07, NFR-08).
 * Blocks all network URLs, javascript: URIs, and file:// escapes outside the trusted asset root.
 */
public final class RendererSecurityPolicy {

    private final Path trustedAssetRoot;

    public RendererSecurityPolicy(Path trustedAssetRoot) {
        this.trustedAssetRoot = trustedAssetRoot.toAbsolutePath().normalize();
    }

    public boolean isAllowedLocation(String location) {
        if (location == null || location.isBlank()) {
            return false;
        }
        String trimmed = location.trim();
        if ("about:blank".equalsIgnoreCase(trimmed)) {
            return true;
        }
        try {
            URI uri = URI.create(trimmed);
            if (!"file".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            Path target = Path.of(uri).toAbsolutePath().normalize();
            return target.startsWith(trustedAssetRoot);
        } catch (Exception e) {
            return false;
        }
    }
}
