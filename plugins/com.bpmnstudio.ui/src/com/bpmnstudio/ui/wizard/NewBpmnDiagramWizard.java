package com.bpmnstudio.ui.wizard;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.INewWizard;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;

import com.bpmnstudio.core.template.BpmnTemplates;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.editor.BpmnStudioEditor;

/**
 * New BPMN 2.0 Diagram Wizard (FR-01).
 */
public final class NewBpmnDiagramWizard extends Wizard implements INewWizard {

    private IStructuredSelection selection;
    private NewDiagramPage page;

    public NewBpmnDiagramWizard() {
        setWindowTitle("New BPMN 2.0 Diagram");
    }

    @Override
    public void init(IWorkbench workbench, IStructuredSelection selection) {
        this.selection = selection;
    }

    @Override
    public void addPages() {
        page = new NewDiagramPage(selection);
        addPage(page);
    }

    @Override
    public boolean performFinish() {
        String containerPath = page.containerText.getText().trim();
        String fileName = page.fileNameText.getText().trim();
        if (!fileName.endsWith(".bpmn") && !fileName.endsWith(".bpmn2")) {
            fileName = fileName + ".bpmn";
        }
        IResource containerRes = ResourcesPlugin.getWorkspace().getRoot().findMember(new Path(containerPath));
        if (!(containerRes instanceof IContainer container)) {
            MessageDialog.openError(getShell(), "Invalid Folder", "Container '" + containerPath + "' does not exist.");
            return false;
        }
        IFile file = container.getFile(new Path(fileName));
        if (file.exists()) {
            MessageDialog.openError(getShell(), "File Exists", "File '" + fileName + "' already exists.");
            return false;
        }

        BpmnTemplates.TemplateType template = BpmnTemplates.TemplateType.values()[Math.max(0, page.templateCombo.getSelectionIndex())];
        String xml = BpmnTemplates.create(
                template,
                page.processIdText.getText().trim(),
                page.processNameText.getText().trim(),
                page.executableCheck.getSelection(),
                "http://bpmn.io/schema/bpmn");

        try {
            file.create(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), true, null);
            List<ITargetRuntime> runtimes = RuntimeRegistry.getInstance().getAllRuntimes();
            int rtIdx = page.runtimeCombo.getSelectionIndex();
            if (rtIdx >= 0 && rtIdx < runtimes.size()) {
                file.setPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID, runtimes.get(rtIdx).getId());
            }
            IWorkbenchPage wbPage = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            IDE.openEditor(wbPage, file, BpmnStudioEditor.EDITOR_ID);
            return true;
        } catch (Exception e) {
            MessageDialog.openError(getShell(), "Create Failed", e.getMessage());
            return false;
        }
    }

    private static final class NewDiagramPage extends WizardPage {

        private final IStructuredSelection selection;
        Text containerText;
        Text fileNameText;
        Text processNameText;
        Text processIdText;
        Button executableCheck;
        Combo runtimeCombo;
        Combo templateCombo;

        NewDiagramPage(IStructuredSelection selection) {
            super("newBpmnDiagramPage");
            this.selection = selection;
            setTitle("New BPMN 2.0 Diagram");
            setDescription("Create a new BPMN 2.0 process or collaboration diagram.");
        }

        @Override
        public void createControl(Composite parent) {
            Composite composite = new Composite(parent, SWT.NONE);
            composite.setLayout(new GridLayout(2, false));

            new Label(composite, SWT.NONE).setText("Folder:");
            containerText = new Text(composite, SWT.BORDER);
            containerText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            containerText.setText(initialContainerPath());

            new Label(composite, SWT.NONE).setText("File name (.bpmn / .bpmn2):");
            fileNameText = new Text(composite, SWT.BORDER);
            fileNameText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            fileNameText.setText("process.bpmn");

            new Label(composite, SWT.NONE).setText("Process Name:");
            processNameText = new Text(composite, SWT.BORDER);
            processNameText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            processNameText.setText("Order Processing");

            new Label(composite, SWT.NONE).setText("Process ID:");
            processIdText = new Text(composite, SWT.BORDER);
            processIdText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            processIdText.setText("order_processing");

            new Label(composite, SWT.NONE).setText("Executable:");
            executableCheck = new Button(composite, SWT.CHECK);
            executableCheck.setSelection(true);

            new Label(composite, SWT.NONE).setText("Target Runtime:");
            runtimeCombo = new Combo(composite, SWT.DROP_DOWN | SWT.READ_ONLY);
            runtimeCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            for (ITargetRuntime rt : RuntimeRegistry.getInstance().getAllRuntimes()) {
                runtimeCombo.add(rt.getName());
            }
            if (runtimeCombo.getItemCount() > 0) {
                runtimeCombo.select(0);
            }

            new Label(composite, SWT.NONE).setText("Starter Template:");
            templateCombo = new Combo(composite, SWT.DROP_DOWN | SWT.READ_ONLY);
            templateCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            for (BpmnTemplates.TemplateType t : BpmnTemplates.TemplateType.values()) {
                templateCombo.add(t.getDisplayName());
            }
            templateCombo.select(1);

            setControl(composite);
        }

        private String initialContainerPath() {
            if (selection != null && !selection.isEmpty() && selection.getFirstElement() instanceof IResource res) {
                IContainer c = (res instanceof IContainer container) ? container : res.getParent();
                if (c != null) {
                    return c.getFullPath().toString();
                }
            }
            return "/";
        }
    }
}
