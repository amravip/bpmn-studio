package com.bpmnstudio.ui.markers;

import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;

import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.core.xml.XmlProblem;

/**
 * Publishes BPMN validation diagnostics into the Eclipse Problems view using
 * stable marker IDs and element references for double-click navigation (FR-06).
 */
public final class BpmnMarkerManager {

    public static final String MARKER_TYPE = "com.bpmnstudio.ui.problemMarker";
    public static final String ATTR_ELEMENT_ID = "bpmnElementId";
    public static final String ATTR_RULE_ID = "bpmnRuleId";

    /** Rule id of the problem marker for a file that does not parse; it is not part of the validation markers. */
    public static final String PARSE_RULE_ID = "bpmn.xml.notWellFormed";

    private BpmnMarkerManager() {
    }

    /**
     * Shows a file that could not be loaded as a standard Eclipse problem (IMarker.PROBLEM) at the parse error's line,
     * so it appears in the Problems view and the Markers navigation. Pass null to remove the marker once the file
     * parses. Only the parse marker is touched; validation markers are left alone.
     */
    public static void updateParseProblem(IFile file, XmlProblem problem) throws CoreException {
        if (file == null || !file.exists()) {
            return;
        }
        for (IMarker existing : file.findMarkers(IMarker.PROBLEM, false, IResource.DEPTH_ZERO)) {
            if (PARSE_RULE_ID.equals(existing.getAttribute(ATTR_RULE_ID, null))) {
                existing.delete();
            }
        }
        if (problem == null) {
            return;
        }
        IMarker marker = file.createMarker(IMarker.PROBLEM);
        marker.setAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR);
        String prefix = problem.repairable() ? "Not well-formed XML: " : "Not opened as a diagram: ";
        marker.setAttribute(IMarker.MESSAGE, prefix + problem.message());
        if (problem.line() > 0) {
            marker.setAttribute(IMarker.LINE_NUMBER, problem.line());
            marker.setAttribute(IMarker.LOCATION, problem.location());
        }
        marker.setAttribute(ATTR_RULE_ID, PARSE_RULE_ID);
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
