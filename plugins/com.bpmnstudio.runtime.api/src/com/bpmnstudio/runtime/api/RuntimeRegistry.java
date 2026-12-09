package com.bpmnstudio.runtime.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.BpmnSchemaValidator;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;

/**
 * Central registry discovering installed target runtimes via Eclipse extension points
 * with failure isolation, FR-07 precedence resolution, and graceful Generic fallback.
 */
public final class RuntimeRegistry {

    public static final String EXTENSION_POINT_ID = "com.bpmnstudio.runtime.api.targetRuntime";

    private static final RuntimeRegistry INSTANCE = new RuntimeRegistry();

    private final Map<String, ITargetRuntime> runtimes = new LinkedHashMap<>();
    private final GenericBpmnRuntime genericRuntime = new GenericBpmnRuntime();
    private boolean extensionsLoaded = false;

    public record ResolutionContext(String fileOverrideId, String projectSettingId, String workspaceSettingId) {
        public static final ResolutionContext EMPTY = new ResolutionContext(null, null, null);
    }

    public enum ResolutionSource {
        FILE_OVERRIDE,
        PROJECT_SETTING,
        WORKSPACE_SETTING,
        AUTO_DETECTED,
        GENERIC_FALLBACK
    }

    public record ResolutionResult(
            ITargetRuntime runtime,
            ResolutionSource source,
            String missingRequestedId,
            String warningMessage) {
    }

    public RuntimeRegistry() {
        runtimes.put(genericRuntime.getId(), genericRuntime);
    }

    public static RuntimeRegistry getInstance() {
        INSTANCE.ensureExtensionsLoaded();
        return INSTANCE;
    }

    private synchronized void ensureExtensionsLoaded() {
        if (extensionsLoaded) {
            return;
        }
        extensionsLoaded = true;
        try {
            IExtensionRegistry registry = Platform.getExtensionRegistry();
            if (registry == null) {
                return;
            }
            IConfigurationElement[] elements = registry.getConfigurationElementsFor(EXTENSION_POINT_ID);
            for (IConfigurationElement el : elements) {
                if (!"runtime".equals(el.getName())) {
                    continue;
                }
                try {
                    Object ext = el.createExecutableExtension("class");
                    if (ext instanceof ITargetRuntime rt) {
                        register(rt);
                    }
                } catch (Throwable t) {
                    // Faulty runtime extension MUST NOT crash the core editor (FR-08, NFR-04)
                    logError("Failed to instantiate BPMN target runtime extension '" + el.getAttribute("id") + "'", t);
                }
            }
        } catch (Throwable t) {
            logError("Error reading BPMN runtime extension registry", t);
        }
    }

    public synchronized void register(ITargetRuntime runtime) {
        if (runtime != null && runtime.getId() != null && !runtime.getId().isBlank()) {
            if (runtimes.containsKey(runtime.getId())) {
                // Replacing silently would change the behaviour of every open editor; keep the first registration.
                logWarning("Duplicate BPMN runtime id '" + runtime.getId() + "' ignored; keeping the first registration");
                return;
            }
            runtimes.put(runtime.getId(), runtime);
        }
    }

    public synchronized void unregister(String runtimeId) {
        if (runtimeId != null && !GenericBpmnRuntime.ID.equals(runtimeId)) {
            runtimes.remove(runtimeId);
        }
    }

    public synchronized List<ITargetRuntime> getAllRuntimes() {
        return Collections.unmodifiableList(new ArrayList<>(runtimes.values()));
    }

    public synchronized Optional<ITargetRuntime> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(runtimes.get(id));
    }

    public GenericBpmnRuntime getGenericRuntime() {
        return genericRuntime;
    }

    /**
     * Resolves the active target runtime following FR-07 precedence:
     * explicit file override > project setting > workspace setting > unambiguous detection > Generic.
     */
    public synchronized ResolutionResult resolve(BpmnDocument document, ResolutionContext context) {
        ResolutionContext ctx = context != null ? context : ResolutionContext.EMPTY;

        if (isSet(ctx.fileOverrideId())) {
            return resolveExplicit(ctx.fileOverrideId(), ResolutionSource.FILE_OVERRIDE);
        }
        if (isSet(ctx.projectSettingId())) {
            return resolveExplicit(ctx.projectSettingId(), ResolutionSource.PROJECT_SETTING);
        }
        if (isSet(ctx.workspaceSettingId())) {
            return resolveExplicit(ctx.workspaceSettingId(), ResolutionSource.WORKSPACE_SETTING);
        }

        // Unambiguous automatic detection across installed non-generic runtimes
        if (document != null) {
            ITargetRuntime best = null;
            int bestConfidence = 0;
            boolean ambiguous = false;

            for (ITargetRuntime rt : runtimes.values()) {
                if (GenericBpmnRuntime.ID.equals(rt.getId())) {
                    continue;
                }
                try {
                    RuntimeDetectionResult res = rt.detect(document);
                    if (res != null && res.isUnambiguous()) {
                        if (res.confidence() > bestConfidence) {
                            best = rt;
                            bestConfidence = res.confidence();
                            ambiguous = false;
                        } else if (res.confidence() == bestConfidence) {
                            ambiguous = true;
                        }
                    }
                } catch (Throwable t) {
                    logError("Runtime detection failed safely for " + rt.getId(), t);
                }
            }

            if (best != null && !ambiguous) {
                return new ResolutionResult(best, ResolutionSource.AUTO_DETECTED, null, null);
            }
            if (ambiguous) {
                return new ResolutionResult(
                        genericRuntime,
                        ResolutionSource.GENERIC_FALLBACK,
                        null,
                        "Multiple target runtimes matched this BPMN file; using Generic BPMN 2.0 until you choose a profile.");
            }
        }

        return new ResolutionResult(genericRuntime, ResolutionSource.GENERIC_FALLBACK, null, null);
    }

    private ResolutionResult resolveExplicit(String requestedId, ResolutionSource source) {
        ITargetRuntime found = runtimes.get(requestedId);
        if (found != null) {
            return new ResolutionResult(found, source, null, null);
        }
        return new ResolutionResult(
                genericRuntime,
                ResolutionSource.GENERIC_FALLBACK,
                requestedId,
                "Requested target runtime '" + requestedId
                        + "' is not installed or failed to load. Falling back to Generic BPMN 2.0 with full XML preservation.");
    }

    /**
     * Executes layered BPMN validation:
     * 1) OMG BPMN 2.0.2 offline XSD schema validation,
     * 2) Core BPMN 2.0 semantic/modeling validation,
     * 3) Active target-runtime validators with failure isolation (FR-06).
     */
    public List<ValidationIssue> validateAll(BpmnDocument document, ITargetRuntime activeRuntime) {
        List<ValidationIssue> all = new ArrayList<>();
        all.addAll(new BpmnSchemaValidator().validate(document));
        all.addAll(new CoreBpmnValidator().validate(document));
        if (activeRuntime != null) {
            for (IBpmnValidator validator : activeRuntime.getValidators()) {
                try {
                    List<ValidationIssue> rtIssues = validator.validate(document);
                    if (rtIssues != null) {
                        all.addAll(rtIssues);
                    }
                } catch (Throwable t) {
                    logError("Runtime validator failed safely for " + activeRuntime.getId(), t);
                }
            }
        }
        return all;
    }

    private static boolean isSet(String s) {
        return s != null && !s.isBlank();
    }

    private static void logError(String msg, Throwable t) {
        try {
            ILog log = Platform.getLog(RuntimeRegistry.class);
            if (log != null) {
                log.error(msg, t);
            }
        } catch (Throwable ignored) {
            System.err.println("[BPMN Studio] " + msg + ": " + t);
        }
    }

    private static void logWarning(String msg) {
        try {
            ILog log = Platform.getLog(RuntimeRegistry.class);
            if (log != null) {
                log.log(new Status(IStatus.WARNING, "com.bpmnstudio.runtime.api", msg));
            }
        } catch (Throwable ignored) {
            System.err.println("[BPMN Studio] " + msg);
        }
    }
}
