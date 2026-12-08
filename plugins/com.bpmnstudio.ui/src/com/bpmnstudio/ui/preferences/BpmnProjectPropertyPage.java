package com.bpmnstudio.ui.preferences;

import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.dialogs.PropertyPage;

import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.editor.BpmnStudioEditor;

/**
 * Eclipse Project Properties page for configuring the project-level default BPMN target runtime (FR-07).
 * Stored in Eclipse project persistent properties without modifying BPMN XML files.
 */
public final class BpmnProjectPropertyPage extends PropertyPage {

    private Combo runtimeCombo;
    private List<ITargetRuntime> runtimes;

    @Override
    protected Control createContents(Composite parent) {
        Composite container = new Composite(parent, SWT.NONE);
        container.setLayout(new GridLayout(2, false));

        Label info = new Label(container, SWT.WRAP);
        info.setText("Select the default BPMN 2.0 target runtime for this project. "
                + "Precedence: explicit file override > project setting > workspace preference > auto-detection > Generic.");
        GridData infoGd = new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1);
        infoGd.widthHint = 420;
        info.setLayoutData(infoGd);

        new Label(container, SWT.NONE).setText("Project Target Runtime:");
        runtimeCombo = new Combo(container, SWT.DROP_DOWN | SWT.READ_ONLY);
        runtimeCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        runtimes = RuntimeRegistry.getInstance().getAllRuntimes();
        runtimeCombo.add("(Inherit Workspace Setting / Auto-Detect)");
        for (ITargetRuntime rt : runtimes) {
            runtimeCombo.add(rt.getName() + " [" + rt.getEngineVersionRange() + "]");
        }

        String currentId = readProjectRuntimeId();
        int sel = 0;
        if (currentId != null && !currentId.isBlank()) {
            for (int i = 0; i < runtimes.size(); i++) {
                if (currentId.equals(runtimes.get(i).getId())) {
                    sel = i + 1;
                    break;
                }
            }
        }
        runtimeCombo.select(sel);
        return container;
    }

    @Override
    public boolean performOk() {
        IProject project = Adapters.adapt(getElement(), IProject.class);
        if (project != null && runtimeCombo != null && !runtimeCombo.isDisposed()) {
            int idx = runtimeCombo.getSelectionIndex();
            String value = (idx > 0 && idx - 1 < runtimes.size()) ? runtimes.get(idx - 1).getId() : null;
            try {
                project.setPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID, value);
            } catch (CoreException e) {
                setErrorMessage("Failed to save project runtime setting: " + e.getMessage());
                return false;
            }
        }
        return true;
    }

    @Override
    protected void performDefaults() {
        if (runtimeCombo != null && !runtimeCombo.isDisposed()) {
            runtimeCombo.select(0);
        }
        super.performDefaults();
    }

    private String readProjectRuntimeId() {
        IProject project = Adapters.adapt(getElement(), IProject.class);
        if (project != null) {
            try {
                return project.getPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID);
            } catch (CoreException ignored) {
                return null;
            }
        }
        return null;
    }
}
