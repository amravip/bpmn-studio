package com.bpmnstudio.ui.handlers;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.handlers.HandlerUtil;

import com.bpmnstudio.ui.markers.BpmnBatchValidationJob;

/**
 * Workspace command handler launching cancellable BPMN batch validation on selected resources (FR-06).
 */
public final class ValidateBpmnHandler extends AbstractHandler {

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        ISelection selection = HandlerUtil.getCurrentSelection(event);
        List<IResource> targets = new ArrayList<>();
        if (selection instanceof IStructuredSelection structured) {
            for (Object item : structured.toList()) {
                IResource res = Adapters.adapt(item, IResource.class);
                if (res != null) {
                    targets.add(res);
                }
            }
        }
        if (!targets.isEmpty()) {
            new BpmnBatchValidationJob(targets).schedule();
        }
        return null;
    }
}
