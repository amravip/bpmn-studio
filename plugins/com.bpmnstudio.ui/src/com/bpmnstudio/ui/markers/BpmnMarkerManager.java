package com.bpmnstudio.ui.markers;

import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;

import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;

/**
 * Publishes BPMN validation diagnostics into the Eclipse Problems view using
 * stable marker IDs and element references for double-click navigation (FR-06).
 */
public final class BpmnMarkerManager {

    public static final String MARKER_TYPE = "com.bpmnstudio.ui.problemMarker";
    public static final String ATTR_ELEMENT_ID = "bpmnElementId";
    public static final String ATTR_RULE_ID = "bpmnRuleId";

    private BpmnMarkerManager() {
    }

    public static void updateMarkers(IFile file, List<ValidationIssue> issues) throws CoreException {
        if (file == null || !file.exists()) {
            return;
        }
        file.deleteMarkers(MARKER_TYPE, true, IResource.DEPTH_ZERO);
        if (issues == null) {
            return;
        }
        for (ValidationIssue issue : issues) {
            IMarker marker = file.createMarker(MARKER_TYPE);
            marker.setAttribute(IMarker.MESSAGE, issue.message());
            marker.setAttribute(IMarker.SEVERITY, toMarkerSeverity(issue.severity()));
            if (issue.elementId() != null && !issue.elementId().isBlank()) {
                marker.setAttribute(ATTR_ELEMENT_ID, issue.elementId());
                marker.setAttribute(IMarker.LOCATION, "Element " + issue.elementId());
            } else {
                marker.setAttribute(IMarker.LOCATION, issue.category().name());
            }
            marker.setAttribute(ATTR_RULE_ID, issue.ruleId());
        }
    }

    private static int toMarkerSeverity(ValidationSeverity severity) {
        return switch (severity) {
            case ERROR -> IMarker.SEVERITY_ERROR;
            case WARNING -> IMarker.SEVERITY_WARNING;
            case INFO -> IMarker.SEVERITY_INFO;
        };
    }
}
