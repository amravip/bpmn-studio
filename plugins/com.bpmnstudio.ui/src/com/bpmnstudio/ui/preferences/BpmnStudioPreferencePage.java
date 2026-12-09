package com.bpmnstudio.ui.preferences;

import java.util.List;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.ComboFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.BpmnUiActivator;

/**
 * Eclipse Workspace preference page for BPMN Studio default target runtime and canvas theme (FR-01, FR-07).
 */
public final class BpmnStudioPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

    public BpmnStudioPreferencePage() {
        super(GRID);
        setDescription("Configure default BPMN 2.0 target runtime profile and modeling preferences.");
    }

    @Override
    public void init(IWorkbench workbench) {
        setPreferenceStore(BpmnUiActivator.getDefault().getPreferenceStore());
    }

    @Override
    protected void createFieldEditors() {
        List<ITargetRuntime> runtimes = RuntimeRegistry.getInstance().getAllRuntimes();
        String[][] entries = new String[runtimes.size()][2];
        for (int i = 0; i < runtimes.size(); i++) {
            ITargetRuntime rt = runtimes.get(i);
            entries[i][0] = rt.getName();
            entries[i][1] = rt.getId();
        }
        addField(new ComboFieldEditor(
                BpmnUiActivator.PREF_DEFAULT_RUNTIME_ID,
                "Default Target Runtime:",
                entries,
                getFieldEditorParent()));
        addField(new ComboFieldEditor(
                BpmnUiActivator.PREF_CANVAS_THEME,
                "Diagram canvas theme:",
                new String[][] {
                        {"Match Eclipse theme", BpmnUiActivator.CANVAS_THEME_AUTO},
                        {"Light", BpmnUiActivator.CANVAS_THEME_LIGHT},
                        {"Dark", BpmnUiActivator.CANVAS_THEME_DARK}},
                getFieldEditorParent()));
        addField(new BooleanFieldEditor(
                BpmnUiActivator.PREF_SHOW_GRID,
                "Show background grid on the diagram canvas",
                getFieldEditorParent()));
    }
}
