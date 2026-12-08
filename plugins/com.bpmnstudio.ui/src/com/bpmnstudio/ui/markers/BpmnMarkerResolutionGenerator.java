package com.bpmnstudio.ui.markers;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IMarkerResolution;
import org.eclipse.ui.IMarkerResolution2;
import org.eclipse.ui.IMarkerResolutionGenerator2;

import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/**
 * Eclipse Problems view Quick Fix generator with preview confirmation for BPMN markers (FR-06, FR-08).
 */
public final class BpmnMarkerResolutionGenerator implements IMarkerResolutionGenerator2 {

    @Override
    public boolean hasResolutions(IMarker marker) {
        return getResolutions(marker).length > 0;
    }

    @Override
    public IMarkerResolution[] getResolutions(IMarker marker) {
        if (marker == null || !(marker.getResource() instanceof IFile)) {
            return new IMarkerResolution[0];
        }
        String ruleId = marker.getAttribute(BpmnMarkerManager.ATTR_RULE_ID, null);
        String elementId = marker.getAttribute(BpmnMarkerManager.ATTR_ELEMENT_ID, null);
        String message = marker.getAttribute(IMarker.MESSAGE, "");
        if (ruleId == null) {
            return new IMarkerResolution[0];
        }

        List<IMarkerResolution> resolutions = new ArrayList<>();

        if ("core.di.missingDiagram".equals(ruleId)) {
            resolutions.add(new GenerateDiResolution());
        }

        ValidationIssue syntheticIssue = new ValidationIssue(
                ruleId, ValidationSeverity.WARNING, ValidationCategory.RUNTIME, elementId, message, null);
        for (ITargetRuntime rt : RuntimeRegistry.getInstance().getAllRuntimes()) {
            for (IQuickFix fix : rt.getQuickFixes(syntheticIssue)) {
                resolutions.add(new RuntimeQuickFixResolution(rt, fix, syntheticIssue));
            }
        }
        return resolutions.toArray(new IMarkerResolution[0]);
    }

    private static final class GenerateDiResolution implements IMarkerResolution2 {
        @Override
        public String getLabel() {
            return "Generate missing BPMNDI diagram layout";
        }

        @Override
        public String getDescription() {
            return "Generates BPMNShape and BPMNEdge geometry for process nodes lacking BPMNDI without altering process semantics.";
        }

        @Override
        public org.eclipse.swt.graphics.Image getImage() {
            return null;
        }

        @Override
        public void run(IMarker marker) {
            if (!(marker.getResource() instanceof IFile file)) {
                return;
            }
            boolean confirmed = MessageDialog.openConfirm(
                    Display.getDefault().getActiveShell(),
                    "Preview Quick Fix",
                    getDescription() + "\n\nApply to '" + file.getName() + "'?");
            if (!confirmed) {
                return;
            }
            try (InputStream in = file.getContents()) {
                BpmnDocument doc = BpmnDocument.load(in.readAllBytes());
                int count = DiagramLayoutGenerator.generateMissingDi(doc);
                if (count > 0) {
                    byte[] updated = doc.toBytes();
                    file.setContents(new ByteArrayInputStream(updated), true, true, null);
                    new BpmnBatchValidationJob(List.of(file)).schedule();
                }
            } catch (Exception ex) {
                MessageDialog.openError(Display.getDefault().getActiveShell(), "Quick Fix Failed", ex.getMessage());
            }
        }
    }

    private static final class RuntimeQuickFixResolution implements IMarkerResolution2 {
        private final ITargetRuntime runtime;
        private final IQuickFix fix;
        private final ValidationIssue issue;

        RuntimeQuickFixResolution(ITargetRuntime runtime, IQuickFix fix, ValidationIssue issue) {
            this.runtime = runtime;
            this.fix = fix;
            this.issue = issue;
        }

        @Override
        public String getLabel() {
            return "[" + runtime.getName() + "] " + fix.getLabel();
        }

        @Override
        public String getDescription() {
            return fix.getPreviewDescription();
        }

        @Override
        public org.eclipse.swt.graphics.Image getImage() {
            return null;
        }

        @Override
        public void run(IMarker marker) {
            if (!(marker.getResource() instanceof IFile file)) {
                return;
            }
            boolean confirmed = MessageDialog.openConfirm(
                    Display.getDefault().getActiveShell(),
                    "Preview Runtime Quick Fix",
                    fix.getPreviewDescription() + "\n\nApply to '" + file.getName() + "'?");
            if (!confirmed) {
                return;
            }
            try (InputStream in = file.getContents()) {
                BpmnDocument doc = BpmnDocument.load(in.readAllBytes());
                ICommand cmd = fix.createCommand(doc, issue);
                if (cmd != null) {
                    new CommandStack().execute(cmd);
                    byte[] updated = doc.toBytes();
                    file.setContents(new ByteArrayInputStream(updated), true, true, null);
                    new BpmnBatchValidationJob(List.of(file)).schedule();
                }
            } catch (Exception ex) {
                MessageDialog.openError(Display.getDefault().getActiveShell(), "Quick Fix Failed", ex.getMessage());
            }
        }
    }
}
