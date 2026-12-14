package com.bpmnstudio.ui.wizard;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.dialogs.IDialogSettings;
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
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.editor.BpmnStudioEditor;

/**
 * New BPMN 2.0 Diagram Wizard (FR-01). The chosen target runtime shapes the file: its vendor namespaces are
 * declared and its targetNamespace convention is used, so engine settings can be edited right away and the
 * engine's own tools recognise the file. The choice is remembered for the next diagram.
 */
public final class NewBpmnDiagramWizard extends Wizard implements INewWizard {

    static final String DEFAULT_TARGET_NAMESPACE = "http://bpmn.io/schema/bpmn";
    private static final String SETTINGS_SECTION = "NewBpmnDiagramWizard";
    private static final String KEY_RUNTIME = "runtimeId";
    private static final String KEY_TEMPLATE = "template";

    private IStructuredSelection selection;
    private NewDiagramPage page;

    public NewBpmnDiagramWizard() {
        setWindowTitle("New BPMN 2.0 Diagram");
        setNeedsProgressMonitor(false);
    }

    @Override
    public void init(IWorkbench workbench, IStructuredSelection selection) {
        this.selection = selection;
    }

    @Override
    public void addPages() {
        page = new NewDiagramPage(selection, settings());
        addPage(page);
    }

    @Override
    public boolean performFinish() {
        IContainer container = page.container();
        if (container == null) {
            return false;
        }
        IFile file = container.getFile(new Path(page.fileName()));
        if (file.exists()) {
            page.setErrorMessage("A file named '" + file.getName() + "' already exists in this folder.");
            return false;
        }

        ITargetRuntime runtime = page.runtime();
        BpmnTemplates.TemplateType template = page.template();
        String xml = BpmnTemplates.create(
                template,
                page.processIdText.getText().trim(),
                page.processNameText.getText().trim(),
                page.executableCheck.getSelection(),
                targetNamespaceFor(runtime),
                runtime == null ? Map.of() : runtime.getVendorNamespaces());

        try {
            file.create(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), true, null);
            if (runtime != null) {
                file.setPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID, runtime.getId());
            }
            IDialogSettings s = settings();
            if (s != null) {
                if (runtime != null) {
                    s.put(KEY_RUNTIME, runtime.getId());
                }
                s.put(KEY_TEMPLATE, template.name());
            }
            IWorkbenchPage wbPage = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            IDE.openEditor(wbPage, file, BpmnStudioEditor.EDITOR_ID);
            return true;
        } catch (CoreException e) {
            MessageDialog.openError(getShell(), "Create Failed", e.getMessage());
            return false;
        }
    }

    static String targetNamespaceFor(ITargetRuntime runtime) {
        String ns = runtime == null ? null : runtime.getNewDiagramTargetNamespace();
        return ns == null || ns.isBlank() ? DEFAULT_TARGET_NAMESPACE : ns;
    }

    private static IDialogSettings settings() {
        BpmnUiActivator ui = BpmnUiActivator.getDefault();
        if (ui == null) {
            return null;
        }
        IDialogSettings root = ui.getDialogSettings();
        IDialogSettings section = root.getSection(SETTINGS_SECTION);
        return section != null ? section : root.addNewSection(SETTINGS_SECTION);
    }

    private static final class NewDiagramPage extends WizardPage {

        /** NCName, as BPMN ids must be; engines also reject ids that start with a digit. */
        private static final Pattern NCNAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_.\\-]*");

        private final IStructuredSelection selection;
        private final IDialogSettings settings;
        private final List<ITargetRuntime> runtimes = RuntimeRegistry.getInstance().getAllRuntimes();

        Text containerText;
        Text fileNameText;
        Text processNameText;
        Text processIdText;
        Button executableCheck;
        Combo runtimeCombo;
        Label runtimeHint;
        Combo templateCombo;

        /** The process id follows the name until the user types an id of their own. */
        private boolean idEdited;
        private boolean updatingId;

        NewDiagramPage(IStructuredSelection selection, IDialogSettings settings) {
            super("newBpmnDiagramPage");
            this.selection = selection;
            this.settings = settings;
            setTitle("BPMN 2.0 Diagram");
            setDescription("Create a process diagram, ready for the engine that will run it.");
        }

        @Override
        public void createControl(Composite parent) {
            Composite composite = new Composite(parent, SWT.NONE);
            composite.setLayout(new GridLayout(2, false));

            containerText = textRow(composite, "&Folder:", initialContainerPath(),
                    "Workspace folder the diagram is created in, for example /my-project/src/main/resources/processes.");
            fileNameText = textRow(composite, "File &name:", "process.bpmn",
                    "File name; .bpmn is added when it has no .bpmn or .bpmn2 extension.");

            separator(composite);

            processNameText = textRow(composite, "Process na&me:", "Order Processing",
                    "Name shown in the engine's task lists and admin tools.");
            processIdText = textRow(composite, "Process &ID:", "order_processing",
                    "Key used to start the process from code, for example runtimeService.startProcessInstanceByKey(\"order_processing\").");
            processNameText.addModifyListener(e -> {
                if (!idEdited) {
                    updatingId = true;
                    processIdText.setText(idFromName(processNameText.getText()));
                    updatingId = false;
                }
                validate();
            });
            processIdText.addModifyListener(e -> {
                if (!updatingId) {
                    idEdited = !processIdText.getText().equals(idFromName(processNameText.getText()));
                }
                validate();
            });

            new Label(composite, SWT.NONE);
            executableCheck = new Button(composite, SWT.CHECK);
            executableCheck.setText("&Executable (deployable to an engine)");
            executableCheck.setToolTipText("Sets isExecutable=\"true\". Engines skip processes that are not executable"
                    + " when they deploy the file.");
            executableCheck.setSelection(true);

            separator(composite);

            Label runtimeLabel = new Label(composite, SWT.NONE);
            runtimeLabel.setText("Target &runtime:");
            runtimeCombo = new Combo(composite, SWT.DROP_DOWN | SWT.READ_ONLY);
            runtimeCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            runtimeCombo.setToolTipText("Engine that will run the process. Its settings appear in the Properties panel.");
            for (ITargetRuntime rt : runtimes) {
                runtimeCombo.add(rt.getName());
            }
            new Label(composite, SWT.NONE);
            runtimeHint = new Label(composite, SWT.WRAP);
            GridData hintData = new GridData(SWT.FILL, SWT.TOP, true, false);
            hintData.widthHint = 360;
            runtimeHint.setLayoutData(hintData);
            runtimeHint.setForeground(composite.getDisplay().getSystemColor(SWT.COLOR_WIDGET_DARK_SHADOW));
            runtimeCombo.addListener(SWT.Selection, e -> updateRuntimeHint());

            Label templateLabel = new Label(composite, SWT.NONE);
            templateLabel.setText("Starter &template:");
            templateCombo = new Combo(composite, SWT.DROP_DOWN | SWT.READ_ONLY);
            templateCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            for (BpmnTemplates.TemplateType t : BpmnTemplates.TemplateType.values()) {
                templateCombo.add(t.getDisplayName());
            }
            templateCombo.select(initialTemplate().ordinal());

            int rt = initialRuntimeIndex();
            if (rt >= 0) {
                runtimeCombo.select(rt);
            }
            updateRuntimeHint();

            containerText.addModifyListener(e -> validate());
            fileNameText.addModifyListener(e -> validate());

            setControl(composite);
            validate();
            setErrorMessage(null);
        }

        @Override
        public void setVisible(boolean visible) {
            super.setVisible(visible);
            if (visible) {
                fileNameText.setFocus();
                fileNameText.setSelection(0, Math.max(0, fileNameText.getText().lastIndexOf('.')));
            }
        }

        ITargetRuntime runtime() {
            int i = runtimeCombo.getSelectionIndex();
            return i >= 0 && i < runtimes.size() ? runtimes.get(i) : null;
        }

        BpmnTemplates.TemplateType template() {
            return BpmnTemplates.TemplateType.values()[Math.max(0, templateCombo.getSelectionIndex())];
        }

        String fileName() {
            String name = fileNameText.getText().trim();
            String lower = name.toLowerCase(Locale.ROOT);
            return lower.endsWith(".bpmn") || lower.endsWith(".bpmn2") ? name : name + ".bpmn";
        }

        IContainer container() {
            String path = containerText.getText().trim();
            if (path.isEmpty()) {
                return null;
            }
            IResource res = ResourcesPlugin.getWorkspace().getRoot().findMember(new Path(path));
            return res instanceof IContainer c && !(c.getType() == IResource.ROOT) && c.isAccessible() ? c : null;
        }

        private void validate() {
            String error = null;
            if (containerText.getText().trim().isEmpty()) {
                error = "Enter the folder the diagram is created in.";
            } else if (container() == null) {
                error = "Folder '" + containerText.getText().trim() + "' does not exist in an open project.";
            } else if (fileNameText.getText().trim().isEmpty()) {
                error = "Enter a file name.";
            } else if (!ResourcesPlugin.getWorkspace().validateName(fileName(), IResource.FILE).isOK()) {
                error = ResourcesPlugin.getWorkspace().validateName(fileName(), IResource.FILE).getMessage();
            } else if (container().getFile(new Path(fileName())).exists()) {
                error = "A file named '" + fileName() + "' already exists in this folder.";
            } else if (processIdText.getText().trim().isEmpty()) {
                error = "Enter a process ID.";
            } else if (!NCNAME.matcher(processIdText.getText().trim()).matches()) {
                error = "Process ID must start with a letter or '_' and use only letters, digits, '_', '-' or '.'.";
            }
            setErrorMessage(error);
            setPageComplete(error == null);
        }

        private void updateRuntimeHint() {
            ITargetRuntime rt = runtime();
            String hint;
            if (rt == null || rt.getVendorNamespaces().isEmpty()) {
                hint = "Standard BPMN 2.0 only, with no engine-specific settings.";
            } else {
                StringBuilder prefixes = new StringBuilder();
                for (String prefix : new TreeMap<>(rt.getVendorNamespaces()).keySet()) {
                    prefixes.append(prefixes.isEmpty() ? "" : ", ").append(prefix).append(':');
                }
                hint = "Declares the " + prefixes + " namespace and uses targetNamespace "
                        + targetNamespaceFor(rt) + ", as " + rt.getName() + " expects.";
            }
            runtimeHint.setText(hint);
            runtimeHint.getParent().layout(true, true);
        }

        /**
         * Same order as the editor's resolution: project setting, then the workspace default (when explicitly set to a
         * real runtime), then the last wizard choice, then Generic BPMN.
         */
        private int initialRuntimeIndex() {
            String projectSetting = null;
            IContainer c = container();
            if (c != null && c.getProject() != null) {
                try {
                    IProject project = c.getProject();
                    projectSetting = project.getPersistentProperty(BpmnStudioEditor.PROP_FILE_RUNTIME_ID);
                } catch (CoreException ignored) {
                    // no project setting
                }
            }
            String last = settings == null ? null : settings.get(KEY_RUNTIME);
            BpmnUiActivator ui = BpmnUiActivator.getDefault();
            String workspace = ui == null ? null : ui.getPreferenceStore().getString(BpmnUiActivator.PREF_DEFAULT_RUNTIME_ID);
            List<String> ids = runtimes.stream().map(ITargetRuntime::getId).toList();
            return initialRuntimeIndex(projectSetting, workspace, last, ids);
        }

        /**
         * Picks the initially selected runtime: project setting, workspace default, last wizard choice, Generic BPMN,
         * then the first available runtime. A blank or Generic workspace default counts as unset.
         *
         * @return index into {@code availableIds}, or -1 when there are none
         */
        static int initialRuntimeIndex(String projectSetting, String workspace, String last, List<String> availableIds) {
            String explicitWorkspace = GenericBpmnRuntime.ID.equals(workspace) ? null : workspace;
            for (String id : new String[] {projectSetting, explicitWorkspace, last, GenericBpmnRuntime.ID}) {
                if (id == null || id.isBlank()) {
                    continue;
                }
                int i = availableIds.indexOf(id);
                if (i >= 0) {
                    return i;
                }
            }
            return availableIds.isEmpty() ? -1 : 0;
        }

        private BpmnTemplates.TemplateType initialTemplate() {
            String last = settings == null ? null : settings.get(KEY_TEMPLATE);
            if (last != null) {
                for (BpmnTemplates.TemplateType t : BpmnTemplates.TemplateType.values()) {
                    if (t.name().equals(last)) {
                        return t;
                    }
                }
            }
            return BpmnTemplates.TemplateType.SIMPLE_WORKFLOW;
        }

        /** "Order Processing" becomes "order_processing"; never starts with a digit. */
        static String idFromName(String name) {
            String id = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (id.isEmpty()) {
                return "";
            }
            return Character.isLetter(id.charAt(0)) || id.charAt(0) == '_' ? id : "_" + id;
        }

        private static Text textRow(Composite parent, String label, String value, String tooltip) {
            Label l = new Label(parent, SWT.NONE);
            l.setText(label);
            l.setToolTipText(tooltip);
            Text t = new Text(parent, SWT.BORDER);
            t.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            t.setText(value);
            t.setToolTipText(tooltip);
            return t;
        }

        private static void separator(Composite parent) {
            Label sep = new Label(parent, SWT.NONE);
            GridData gd = new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1);
            gd.heightHint = 4;
            sep.setLayoutData(gd);
        }

        private String initialContainerPath() {
            if (selection != null && !selection.isEmpty() && selection.getFirstElement() instanceof IResource res) {
                IContainer c = (res instanceof IContainer container) ? container : res.getParent();
                if (c != null) {
                    return c.getFullPath().toString();
                }
            }
            return "";
        }
    }
}
