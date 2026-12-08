package com.bpmnstudio.ui.markers;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.core.runtime.jobs.Job;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.editor.BpmnStudioEditor;
import com.bpmnstudio.ui.java.JavaReferenceValidator;
import com.bpmnstudio.ui.java.JavaTypeSupport;
import com.bpmnstudio.ui.java.JavaTypeSupports;

/**
 * Cancellable background Eclipse {@link Job} for project/folder-level BPMN batch validation (FR-06, NFR-02).
 * Runs off the SWT UI thread and NEVER modifies any BPMN file.
 */
public final class BpmnBatchValidationJob extends Job {

    private static final JavaTypeSupport JAVA_TYPES = JavaTypeSupports.create();

    private final List<IResource> roots;

    public BpmnBatchValidationJob(List<IResource> roots) {
        super("Validating BPMN 2.0 Diagrams");
        this.roots = roots != null ? new ArrayList<>(roots) : List.of();
        setUser(true);
    }

    @Override
    protected IStatus run(IProgressMonitor monitor) {
        List<IFile> bpmnFiles = new ArrayList<>();
        try {
            for (IResource root : roots) {
                if (monitor.isCanceled()) {
                    return Status.CANCEL_STATUS;
                }
                collectBpmnFiles(root, bpmnFiles, monitor);
            }
        } catch (CoreException e) {
            return e.getStatus();
        }

        SubMonitor sub = SubMonitor.convert(monitor, "Validating " + bpmnFiles.size() + " BPMN file(s)", bpmnFiles.size());
        String workspaceDefault = BpmnUiActivator.getDefault() != null
                ? BpmnUiActivator.getDefault().getPreferenceStore().getString(BpmnUiActivator.PREF_DEFAULT_RUNTIME_ID)
                : null;
        if (GenericBpmnRuntime.ID.equals(workspaceDefault)) {
            workspaceDefault = null;
        }

        for (IFile file : bpmnFiles) {
            if (sub.isCanceled()) {
                return Status.CANCEL_STATUS;
            }
            sub.subTask("Validating " + file.getProjectRelativePath());
            validateSingleFile(file, workspaceDefault);
            sub.worked(1);
        }
        return Status.OK_STATUS;
    }

    private static void validateSingleFile(IFile file, String workspaceDefault) {
        try {
            byte[] bytes;
            try (InputStream in = file.getContents()) {
                bytes = in.readAllBytes();
            }
            BpmnDocument doc = BpmnDocument.load(bytes);
            String fileOverride = file.getPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID);
            String projectSetting = file.getProject().getPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID);

            RuntimeRegistry registry = RuntimeRegistry.getInstance();
            RuntimeRegistry.ResolutionResult resolved = registry.resolve(
                    doc,
                    new RuntimeRegistry.ResolutionContext(fileOverride, projectSetting, workspaceDefault));

            List<ValidationIssue> issues = new ArrayList<>(registry.validateAll(doc, resolved.runtime()));
            issues.addAll(JavaReferenceValidator.check(file.getProject(), resolved.runtime(), doc, JAVA_TYPES));
            BpmnMarkerManager.updateMarkers(file, issues);
        } catch (Exception ex) {
            try {
                BpmnMarkerManager.updateMarkers(file, List.of(
                        ValidationIssue.error(
                                "core.xml.parseError",
                                ValidationCategory.XML_WELL_FORMEDNESS,
                                null,
                                "Malformed or unsafe BPMN XML: " + ex.getMessage())));
            } catch (CoreException ignored) {
                // ignore marker write errors on inaccessible resources
            }
        }
    }

    private static void collectBpmnFiles(IResource resource, List<IFile> acc, IProgressMonitor monitor) throws CoreException {
        if (resource == null || !resource.exists() || monitor.isCanceled()) {
            return;
        }
        if (resource instanceof IFile file) {
            String ext = file.getFileExtension();
            if ("bpmn".equalsIgnoreCase(ext) || "bpmn2".equalsIgnoreCase(ext)) {
                acc.add(file);
            }
        } else if (resource instanceof IContainer container) {
            for (IResource member : container.members()) {
                if (monitor.isCanceled()) {
                    return;
                }
                if (!member.isDerived()) {
                    collectBpmnFiles(member, acc, monitor);
                }
            }
        }
    }
}
