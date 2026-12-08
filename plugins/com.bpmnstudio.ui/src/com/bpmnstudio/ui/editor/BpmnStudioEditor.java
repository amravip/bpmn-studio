package com.bpmnstudio.ui.editor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.dialogs.SaveAsDialog;
import org.eclipse.ui.ide.IGotoMarker;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.command.ApplyGraphicalSyncCommand;
import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.command.SetDocumentationCommand;
import com.bpmnstudio.core.command.SetFlowConditionCommand;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.xml.BpmnNamespaces;
import com.bpmnstudio.renderer.IBpmnRenderer;
import com.bpmnstudio.renderer.SwtBpmnJsRenderer;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.markers.BpmnMarkerManager;

/**
 * Primary multi-page Eclipse editor for {@code .bpmn} and {@code .bpmn2} files (FR-01..FR-07).
 *
 * <ul>
 *   <li>Page 0: Graphical BPMN 2.0 Canvas + Runtime Switcher Toolbar + Contextual Properties Panel.</li>
 *   <li>Page 1: Editable XML Source view with safe synchronization (never overwrites valid DOM on invalid XML).</li>
 * </ul>
 */
public final class BpmnStudioEditor extends MultiPageEditorPart implements IGotoMarker, IResourceChangeListener {

    public static final String EDITOR_ID = "com.bpmnstudio.ui.editor.BpmnStudioEditor";
    public static final QualifiedName PROP_FILE_RUNTIME_ID = new QualifiedName("com.bpmnstudio", "targetRuntimeId");

    private BpmnDocument document;
    private final CommandStack commandStack = new CommandStack();
    private ITargetRuntime activeRuntime;
    private IBpmnRenderer renderer;
    private BpmnOutlinePage outlinePage;

    private Combo runtimeCombo;
    private Label statusLabel;
    private ScrolledComposite propertiesScroll;
    private Composite propertiesContent;
    private Text sourceText;
    private Label sourceErrorLabel;

    private String selectedElementId;
    private CustomTaskDescriptor pendingCustomTask;
    private boolean dirty;
    private boolean savingInternally;
    private boolean syncingSourceText;

    @Override
    public void init(IEditorSite site, IEditorInput input) throws PartInitException {
        super.init(site, input);
        setPartName(input.getName());
        loadDocumentFromInput(input);
        resolveTargetRuntime();
        discoverProjectResourcesAsync();
        ResourcesPlugin.getWorkspace().addResourceChangeListener(this, IResourceChangeEvent.POST_CHANGE);
        commandStack.addListener(stack -> {
            setDirty(true);
            refreshSourceTextFromDocument();
            if (outlinePage != null) {
                outlinePage.refresh(document);
            }
        });
    }

    /**
     * Scans declarative project resources (such as {@code .wid} work item definitions) off the UI thread
     * and passes plain text content to the active runtime without executing code (FR-09, NFR-02, NFR-08).
     */
    private void discoverProjectResourcesAsync() {
        if (!(getEditorInput() instanceof IFileEditorInput fileInput) || activeRuntime == null) {
            return;
        }
        IContainer project = fileInput.getFile().getProject();
        ITargetRuntime targetRuntime = activeRuntime;
        Job scanJob = new Job("Discovering BPMN runtime resources") {
            @Override
            protected IStatus run(IProgressMonitor monitor) {
                try {
                    scanDeclarativeFiles(project, targetRuntime, monitor);
                    Display.getDefault().asyncExec(() -> rebuildPropertiesPanel(selectedElementId));
                } catch (CoreException ignored) {
                    // non-fatal workspace scan failure
                }
                return Status.OK_STATUS;
            }
        };
        scanJob.setSystem(true);
        scanJob.schedule();
    }

    private static void scanDeclarativeFiles(IContainer container, ITargetRuntime runtime, IProgressMonitor monitor)
            throws CoreException {
        if (container == null || !container.exists() || monitor.isCanceled()) {
            return;
        }
        for (IResource member : container.members()) {
            if (monitor.isCanceled()) {
                return;
            }
            if (member.isDerived()) {
                continue;
            }
            if (member instanceof IContainer sub) {
                scanDeclarativeFiles(sub, runtime, monitor);
            } else if (member instanceof IFile f && "wid".equalsIgnoreCase(f.getFileExtension())) {
                try (InputStream in = f.getContents()) {
                    String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    runtime.onProjectResource(f.getName(), content);
                } catch (Exception ignored) {
                    // never fail editor startup on malformed optional descriptor file
                }
            }
        }
    }

    private void loadDocumentFromInput(IEditorInput input) throws PartInitException {
        if (input instanceof IFileEditorInput fileInput) {
            IFile file = fileInput.getFile();
            try (InputStream in = file.getContents()) {
                byte[] bytes = in.readAllBytes();
                this.document = BpmnDocument.load(bytes);
            } catch (Exception e) {
                throw new PartInitException("Failed to open BPMN 2.0 file '" + file.getName() + "': " + e.getMessage(), e);
            }
        } else {
            throw new PartInitException("Unsupported editor input: " + input.getClass().getName());
        }
    }

    private void resolveTargetRuntime() {
        String fileOverride = null;
        String projectSetting = null;
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            try {
                fileOverride = fileInput.getFile().getPersistentProperty(PROP_FILE_RUNTIME_ID);
                projectSetting = fileInput.getFile().getProject().getPersistentProperty(PROP_FILE_RUNTIME_ID);
            } catch (CoreException ignored) {
                // fall back to workspace/detection
            }
        }
        String workspaceDefault = BpmnUiActivator.getDefault() != null
                ? BpmnUiActivator.getDefault().getPreferenceStore().getString(BpmnUiActivator.PREF_DEFAULT_RUNTIME_ID)
                : null;
        if (com.bpmnstudio.runtime.api.GenericBpmnRuntime.ID.equals(workspaceDefault)) {
            // Allow auto-detection when workspace preference is default Generic
            workspaceDefault = null;
        }
        RuntimeRegistry.ResolutionResult result = RuntimeRegistry.getInstance().resolve(
                document,
                new RuntimeRegistry.ResolutionContext(fileOverride, projectSetting, workspaceDefault));
        this.activeRuntime = result.runtime();
        if (result.warningMessage() != null && statusLabel != null && !statusLabel.isDisposed()) {
            statusLabel.setText(result.warningMessage());
        }
    }

    @Override
    protected void createPages() {
        createDiagramPage();
        createXmlSourcePage();
        runValidation();
    }

    private void createDiagramPage() {
        Composite root = new Composite(getContainer(), SWT.NONE);
        root.setLayout(new GridLayout(1, false));

        // Toolbar row
        Composite toolbar = new Composite(root, SWT.NONE);
        toolbar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        toolbar.setLayout(new GridLayout(11, false));

        Label rtLabel = new Label(toolbar, SWT.NONE);
        rtLabel.setText("Runtime:");

        runtimeCombo = new Combo(toolbar, SWT.DROP_DOWN | SWT.READ_ONLY);
        List<ITargetRuntime> allRuntimes = RuntimeRegistry.getInstance().getAllRuntimes();
        int selectedIdx = 0;
        for (int i = 0; i < allRuntimes.size(); i++) {
            ITargetRuntime rt = allRuntimes.get(i);
            runtimeCombo.add(rt.getName());
            if (activeRuntime != null && rt.getId().equals(activeRuntime.getId())) {
                selectedIdx = i;
            }
        }
        runtimeCombo.select(selectedIdx);
        runtimeCombo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                int idx = runtimeCombo.getSelectionIndex();
                if (idx >= 0 && idx < allRuntimes.size()) {
                    switchTargetRuntime(allRuntimes.get(idx));
                }
            }
        });

        Button validateBtn = new Button(toolbar, SWT.PUSH);
        validateBtn.setText("Validate");
        validateBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                runValidation();
            }
        });

        Button undoBtn = new Button(toolbar, SWT.PUSH);
        undoBtn.setText("Undo");
        undoBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (commandStack.canUndo()) {
                    commandStack.undo();
                    reloadRendererFromDocument();
                }
            }
        });

        Button redoBtn = new Button(toolbar, SWT.PUSH);
        redoBtn.setText("Redo");
        redoBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (commandStack.canRedo()) {
                    commandStack.redo();
                    reloadRendererFromDocument();
                }
            }
        });

        Button zoomFitBtn = new Button(toolbar, SWT.PUSH);
        zoomFitBtn.setText("Fit");
        zoomFitBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (renderer != null) {
                    renderer.zoom("fit");
                }
            }
        });

        Button repairLayoutBtn = new Button(toolbar, SWT.PUSH);
        repairLayoutBtn.setText("Generate/Repair DI");
        repairLayoutBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                int generated = DiagramLayoutGenerator.generateMissingDi(document);
                if (generated > 0) {
                    setDirty(true);
                    reloadRendererFromDocument();
                    refreshSourceTextFromDocument();
                    runValidation();
                    statusLabel.setText("Generated " + generated + " missing BPMNDI elements.");
                } else {
                    statusLabel.setText("All process elements already have BPMNDI geometry.");
                }
            }
        });

        Button exportSvgBtn = new Button(toolbar, SWT.PUSH);
        exportSvgBtn.setText("Export SVG");
        exportSvgBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                exportSvgAction();
            }
        });

        Button exportPngBtn = new Button(toolbar, SWT.PUSH);
        exportPngBtn.setText("Export PNG");
        exportPngBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                exportPngAction();
            }
        });

        statusLabel = new Label(toolbar, SWT.NONE);
        statusLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        statusLabel.setText("Profile: " + (activeRuntime != null ? activeRuntime.getName() : "Generic BPMN 2.0"));

        // Split canvas + contextual properties panel
        SashForm sash = new SashForm(root, SWT.HORIZONTAL);
        sash.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Composite canvasHost = new Composite(sash, SWT.BORDER);
        renderer = new SwtBpmnJsRenderer();
        renderer.createControl(canvasHost, new IBpmnRenderer.Listener() {
            @Override
            public void onRendererReady() {
                Display.getDefault().asyncExec(() -> {
                    boolean dark = BpmnUiActivator.getDefault() != null
                            && BpmnUiActivator.getDefault().getPreferenceStore().getBoolean(BpmnUiActivator.PREF_DARK_CANVAS);
                    renderer.setDarkTheme(dark);
                    if (document.isGraphicalReadOnly()) {
                        renderer.setReadOnly(true, document.getGraphicalReadOnlyReason());
                    }
                    reloadRendererFromDocument();
                });
            }

            @Override
            public void onSelectionChanged(List<IBpmnRenderer.SelectedElement> selection) {
                Display.getDefault().asyncExec(() -> {
                    selectedElementId = selection.isEmpty() ? null : selection.get(0).id();
                    rebuildPropertiesPanel(selectedElementId);
                });
            }

            @Override
            public void onDiagramXmlChanged(String rendererXml) {
                Display.getDefault().asyncExec(() -> {
                    try {
                        commandStack.execute(new ApplyGraphicalSyncCommand(document, rendererXml));
                        runValidation();
                    } catch (Exception ex) {
                        statusLabel.setText("Preservation guard: " + ex.getMessage());
                        MessageDialog.openWarning(getSite().getShell(), "XML Preservation Guard", ex.getMessage());
                        reloadRendererFromDocument();
                    }
                });
            }

            @Override
            public void onRendererError(String message) {
                Display.getDefault().asyncExec(() -> {
                    if (statusLabel != null && !statusLabel.isDisposed()) {
                        statusLabel.setText("Renderer: " + message);
                    }
                });
            }

            @Override
            public void onCustomTaskCreated(String elementId) {
                Display.getDefault().asyncExec(() -> {
                    CustomTaskDescriptor task = pendingCustomTask;
                    pendingCustomTask = null;
                    if (task != null && elementId != null && document.findElementById(elementId) != null) {
                        Map<String, String> vendorNs = activeRuntime.getVendorNamespaces();
                        for (Map.Entry<String, String> attr : task.defaultAttributes().entrySet()) {
                            String qName = attr.getKey();
                            String nsUri = null;
                            String local = qName;
                            int colon = qName.indexOf(':');
                            if (colon > 0) {
                                String prefix = qName.substring(0, colon);
                                nsUri = vendorNs.get(prefix);
                                local = qName.substring(colon + 1);
                            }
                            commandStack.execute(new SetAttributeCommand(
                                    document, elementId, nsUri, qName, local, attr.getValue()));
                        }
                        selectedElementId = elementId;
                        rebuildPropertiesPanel(elementId);
                        runValidation();
                    }
                });
            }
        });

        propertiesScroll = new ScrolledComposite(sash, SWT.V_SCROLL | SWT.H_SCROLL | SWT.BORDER);
        propertiesScroll.setExpandHorizontal(true);
        propertiesScroll.setExpandVertical(true);
        propertiesContent = new Composite(propertiesScroll, SWT.NONE);
        propertiesContent.setLayout(new GridLayout(2, false));
        propertiesScroll.setContent(propertiesContent);

        sash.setWeights(75, 25);
        rebuildPropertiesPanel(null);

        int idx = addPage(root);
        setPageText(idx, "Diagram");
    }

    private void createXmlSourcePage() {
        Composite container = new Composite(getContainer(), SWT.NONE);
        container.setLayout(new GridLayout(1, false));

        Composite bar = new Composite(container, SWT.NONE);
        bar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        bar.setLayout(new GridLayout(2, false));

        Button applySourceBtn = new Button(bar, SWT.PUSH);
        applySourceBtn.setText("Apply XML Source to Diagram");
        applySourceBtn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                applySourceEdits();
            }
        });

        sourceErrorLabel = new Label(bar, SWT.NONE);
        sourceErrorLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        sourceErrorLabel.setText("Source synchronized with diagram.");

        sourceText = new Text(container, SWT.MULTI | SWT.BORDER | SWT.H_SCROLL | SWT.V_SCROLL);
        sourceText.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        refreshSourceTextFromDocument();

        int idx = addPage(container);
        setPageText(idx, "XML Source");
    }

    private void applySourceEdits() {
        if (sourceText == null || sourceText.isDisposed()) {
            return;
        }
        String text = sourceText.getText();
        try {
            // Invalid XML throws before mutating in-memory DOM (FR-04)
            document.replaceFromSourceXml(text);
            sourceErrorLabel.setText("XML Source valid and synced to diagram.");
            setDirty(true);
            reloadRendererFromDocument();
            runValidation();
            if (outlinePage != null) {
                outlinePage.refresh(document);
            }
        } catch (Exception ex) {
            sourceErrorLabel.setText("Invalid XML (diagram kept intact): " + ex.getMessage());
        }
    }

    private void switchTargetRuntime(ITargetRuntime newRuntime) {
        // Explicit, non-destructive runtime switch: never rewrites BPMN XML (FR-07)
        this.activeRuntime = newRuntime;
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            try {
                fileInput.getFile().setPersistentProperty(PROP_FILE_RUNTIME_ID, newRuntime.getId());
            } catch (CoreException ignored) {
                // non-fatal
            }
        }
        statusLabel.setText("Active profile: " + newRuntime.getName() + " (non-destructive switch)");
        rebuildPropertiesPanel(selectedElementId);
        runValidation();
    }

    private void rebuildPropertiesPanel(String elementId) {
        if (propertiesContent == null || propertiesContent.isDisposed()) {
            return;
        }
        for (Control c : propertiesContent.getChildren()) {
            c.dispose();
        }

        Element target = (elementId != null)
                ? document.findElementById(elementId)
                : (document.getProcesses().isEmpty() ? document.getDefinitionsElement() : document.getProcesses().get(0));

        if (target == null) {
            new Label(propertiesContent, SWT.NONE).setText("No element selected.");
            propertiesContent.layout(true);
            return;
        }

        String targetId = target.getAttribute("id");
        String localName = target.getLocalName() != null ? target.getLocalName() : target.getNodeName();

        Label header = new Label(propertiesContent, SWT.NONE);
        header.setText("Element: " + localName + " [" + activeRuntime.getName() + "]");
        GridData headerGd = new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1);
        header.setLayoutData(headerGd);

        // Reference-aware ID editor (FR-05)
        new Label(propertiesContent, SWT.NONE).setText("ID:");
        Text idField = new Text(propertiesContent, SWT.BORDER);
        idField.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        idField.setText(targetId != null ? targetId : "");
        idField.addListener(SWT.FocusOut, ev -> {
            String newId = idField.getText().trim();
            if (!newId.isBlank() && targetId != null && !newId.equals(targetId)) {
                try {
                    commandStack.execute(new RenameIdCommand(document, targetId, newId));
                    selectedElementId = newId;
                    reloadRendererFromDocument();
                    runValidation();
                } catch (Exception ex) {
                    idField.setText(targetId);
                    statusLabel.setText("ID rename rejected: " + ex.getMessage());
                }
            }
        });

        // Standard Name editor
        new Label(propertiesContent, SWT.NONE).setText("Name:");
        Text nameField = new Text(propertiesContent, SWT.BORDER);
        nameField.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        nameField.setText(target.getAttribute("name"));
        nameField.addListener(SWT.FocusOut, ev -> {
            String newName = nameField.getText();
            if (!newName.equals(target.getAttribute("name")) && targetId != null && !targetId.isBlank()) {
                commandStack.execute(new SetAttributeCommand(document, targetId, "name", newName));
                reloadRendererFromDocument();
            }
        });

        // Documentation editor (FR-05)
        new Label(propertiesContent, SWT.NONE).setText("Documentation:");
        Text docField = new Text(propertiesContent, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
        GridData docGd = new GridData(SWT.FILL, SWT.CENTER, true, false);
        docGd.heightHint = 48;
        docField.setLayoutData(docGd);
        String currentDoc = readChildText(target, "documentation");
        docField.setText(currentDoc);
        docField.addListener(SWT.FocusOut, ev -> {
            String newDoc = docField.getText();
            if (!newDoc.equals(currentDoc) && targetId != null && !targetId.isBlank()) {
                commandStack.execute(new SetDocumentationCommand(document, targetId, newDoc));
            }
        });

        // Sequence flow condition expression editor (FR-05)
        if ("sequenceFlow".equals(localName) && targetId != null && !targetId.isBlank()) {
            Element condEl = findDirectBpmnChild(target, "conditionExpression");
            String currentExpr = condEl != null ? condEl.getTextContent() : "";
            String currentLang = condEl != null ? condEl.getAttribute("language") : "";

            new Label(propertiesContent, SWT.NONE).setText("Condition Expr:");
            Text exprField = new Text(propertiesContent, SWT.BORDER | SWT.MULTI | SWT.WRAP);
            GridData exprGd = new GridData(SWT.FILL, SWT.CENTER, true, false);
            exprGd.heightHint = 40;
            exprField.setLayoutData(exprGd);
            exprField.setText(currentExpr != null ? currentExpr : "");

            new Label(propertiesContent, SWT.NONE).setText("Expr Language:");
            Text langField = new Text(propertiesContent, SWT.BORDER);
            langField.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            langField.setText(currentLang != null ? currentLang : "");

            Runnable applyCondition = () -> {
                String expr = exprField.getText();
                String lang = langField.getText().trim();
                if (!expr.equals(currentExpr) || !lang.equals(currentLang)) {
                    commandStack.execute(new SetFlowConditionCommand(document, targetId, expr, lang));
                    runValidation();
                }
            };
            exprField.addListener(SWT.FocusOut, ev -> applyCondition.run());
            langField.addListener(SWT.FocusOut, ev -> applyCondition.run());
        }

        // Runtime-contributed typed property descriptors (FR-05, FR-08)
        List<PropertyDescriptor> descriptors = activeRuntime.getPropertyDescriptors(localName);
        for (PropertyDescriptor pd : descriptors) {
            if (!pd.appliesTo(localName) || "name".equals(pd.localAttributeName())) {
                continue;
            }
            Label lbl = new Label(propertiesContent, SWT.NONE);
            lbl.setText(pd.label() + ":");
            lbl.setToolTipText(pd.description());

            String current = (pd.namespaceUri() != null && !pd.namespaceUri().isBlank())
                    ? target.getAttributeNS(pd.namespaceUri(), pd.localAttributeName())
                    : target.getAttribute(pd.localAttributeName());
            String safeCurrent = current != null ? current : "";

            if (pd.fieldType() == PropertyDescriptor.FieldType.BOOLEAN) {
                Button check = new Button(propertiesContent, SWT.CHECK);
                check.setSelection("true".equalsIgnoreCase(safeCurrent));
                check.addSelectionListener(new SelectionAdapter() {
                    @Override
                    public void widgetSelected(SelectionEvent e) {
                        if (targetId != null && !targetId.isBlank()) {
                            commandStack.execute(new SetAttributeCommand(
                                    document, targetId, pd.namespaceUri(), pd.qualifiedAttributeName(),
                                    pd.localAttributeName(), String.valueOf(check.getSelection())));
                            runValidation();
                        }
                    }
                });
            } else if (pd.fieldType() == PropertyDescriptor.FieldType.ENUM && !pd.allowedValues().isEmpty()) {
                Combo combo = new Combo(propertiesContent, SWT.DROP_DOWN | SWT.READ_ONLY);
                combo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
                combo.add("");
                for (String v : pd.allowedValues()) {
                    combo.add(v);
                }
                int idx = pd.allowedValues().indexOf(safeCurrent);
                combo.select(idx >= 0 ? idx + 1 : 0);
                combo.addSelectionListener(new SelectionAdapter() {
                    @Override
                    public void widgetSelected(SelectionEvent e) {
                        if (targetId != null && !targetId.isBlank()) {
                            String val = combo.getText();
                            commandStack.execute(new SetAttributeCommand(
                                    document, targetId, pd.namespaceUri(), pd.qualifiedAttributeName(),
                                    pd.localAttributeName(), val.isBlank() ? null : val));
                            runValidation();
                        }
                    }
                });
            } else {
                Text field = new Text(propertiesContent, SWT.BORDER);
                field.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
                field.setText(safeCurrent);
                field.addListener(SWT.FocusOut, ev -> {
                    String val = field.getText();
                    if (!val.equals(safeCurrent) && targetId != null && !targetId.isBlank()) {
                        commandStack.execute(new SetAttributeCommand(
                                document, targetId, pd.namespaceUri(), pd.qualifiedAttributeName(),
                                pd.localAttributeName(), val.isBlank() ? null : val));
                        reloadRendererFromDocument();
                        runValidation();
                    }
                });
            }
        }

        // Runtime Custom Tasks palette actions (FR-08, FR-09)
        List<CustomTaskDescriptor> customTasks = activeRuntime.getCustomTasks();
        if (!customTasks.isEmpty() && !document.isGraphicalReadOnly()) {
            Label ctHeader = new Label(propertiesContent, SWT.NONE);
            ctHeader.setText("Add " + activeRuntime.getName() + " Custom Task:");
            ctHeader.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
            for (CustomTaskDescriptor ct : customTasks) {
                Button addBtn = new Button(propertiesContent, SWT.PUSH);
                addBtn.setText("+ " + ct.name());
                addBtn.setToolTipText(ct.description());
                addBtn.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
                addBtn.addSelectionListener(new SelectionAdapter() {
                    @Override
                    public void widgetSelected(SelectionEvent e) {
                        pendingCustomTask = ct;
                        if (renderer != null) {
                            renderer.addCustomTask(ct.baseBpmnType(), ct.name());
                        }
                    }
                });
            }
        }

        propertiesContent.layout(true);
        propertiesScroll.setMinSize(propertiesContent.computeSize(SWT.DEFAULT, SWT.DEFAULT));
    }

    private static Element findDirectBpmnChild(Element parent, String localName) {
        Node c = parent.getFirstChild();
        while (c != null) {
            if (c instanceof Element el && BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())
                    && localName.equals(el.getLocalName())) {
                return el;
            }
            c = c.getNextSibling();
        }
        return null;
    }

    private static String readChildText(Element parent, String localName) {
        Element el = findDirectBpmnChild(parent, localName);
        return el != null && el.getTextContent() != null ? el.getTextContent() : "";
    }

    private void runValidation() {
        if (document == null) {
            return;
        }
        List<ValidationIssue> issues = RuntimeRegistry.getInstance().validateAll(document, activeRuntime);
        if (renderer != null) {
            renderer.setValidationMarkers(issues);
        }
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            try {
                BpmnMarkerManager.updateMarkers(fileInput.getFile(), issues);
            } catch (CoreException ignored) {
                // ignore marker update failures on read-only/closed resources
            }
        }
        if (statusLabel != null && !statusLabel.isDisposed()) {
            long errors = issues.stream().filter(i -> i.severity() == com.bpmnstudio.core.validation.ValidationSeverity.ERROR).count();
            long warnings = issues.stream().filter(i -> i.severity() == com.bpmnstudio.core.validation.ValidationSeverity.WARNING).count();
            statusLabel.setText(String.format("Profile: %s | Errors: %d | Warnings: %d",
                    activeRuntime.getName(), errors, warnings));
        }
    }

    private void exportSvgAction() {
        if (renderer == null) {
            return;
        }
        FileDialog dialog = new FileDialog(getSite().getShell(), SWT.SAVE);
        dialog.setFilterExtensions(new String[]{"*.svg"});
        dialog.setFileName(getPartName().replaceAll("\\.bpmn2?$", "") + ".svg");
        String targetPath = dialog.open();
        if (targetPath != null) {
            try {
                String sanitizedSvg = renderer.exportSanitizedSvg();
                Files.writeString(Path.of(targetPath), sanitizedSvg, StandardCharsets.UTF_8);
                statusLabel.setText("Exported sanitized SVG to " + targetPath);
            } catch (IOException ex) {
                MessageDialog.openError(getSite().getShell(), "SVG Export Failed", ex.getMessage());
            }
        }
    }

    private void exportPngAction() {
        if (renderer == null) {
            return;
        }
        FileDialog dialog = new FileDialog(getSite().getShell(), SWT.SAVE);
        dialog.setFilterExtensions(new String[]{"*.png"});
        dialog.setFileName(getPartName().replaceAll("\\.bpmn2?$", "") + ".png");
        String targetPath = dialog.open();
        if (targetPath != null) {
            renderer.requestPngExport(pngBytes -> Display.getDefault().asyncExec(() -> {
                try {
                    Files.write(Path.of(targetPath), pngBytes);
                    statusLabel.setText("Exported PNG to " + targetPath);
                } catch (IOException ex) {
                    MessageDialog.openError(getSite().getShell(), "PNG Export Failed", ex.getMessage());
                }
            }));
        }
    }

    private void reloadRendererFromDocument() {
        if (renderer == null || document == null) {
            return;
        }
        try {
            renderer.loadXml(document.toXmlString());
        } catch (IOException ex) {
            if (statusLabel != null && !statusLabel.isDisposed()) {
                statusLabel.setText("Error preparing XML for canvas: " + ex.getMessage());
            }
        }
    }

    private void refreshSourceTextFromDocument() {
        if (sourceText == null || sourceText.isDisposed() || document == null) {
            return;
        }
        try {
            syncingSourceText = true;
            sourceText.setText(document.toXmlString());
        } catch (IOException ignored) {
            // keep last source text
        } finally {
            syncingSourceText = false;
        }
    }

    @Override
    public void doSave(IProgressMonitor monitor) {
        if (document == null) {
            return;
        }
        if (document.isGraphicalReadOnly() && getActivePage() == 0) {
            MessageDialog.openWarning(getSite().getShell(), "Graphical Save Blocked",
                    document.getGraphicalReadOnlyReason());
            return;
        }
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            IFile file = fileInput.getFile();
            try {
                byte[] bytes = document.toBytes();
                savingInternally = true;
                file.setContents(new ByteArrayInputStream(bytes), true, true, monitor);
                document.markSaved(bytes);
                setDirty(false);
                runValidation();
            } catch (Exception e) {
                MessageDialog.openError(getSite().getShell(), "Save Failed",
                        "Could not safely save BPMN file: " + e.getMessage());
            } finally {
                savingInternally = false;
            }
        }
    }

    @Override
    public void doSaveAs() {
        SaveAsDialog dialog = new SaveAsDialog(getSite().getShell());
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            dialog.setOriginalFile(fileInput.getFile());
        }
        if (dialog.open() == SaveAsDialog.OK) {
            IPath path = dialog.getResult();
            if (path != null) {
                IFile newFile = ResourcesPlugin.getWorkspace().getRoot().getFile(path);
                try {
                    byte[] bytes = document.toBytes();
                    if (newFile.exists()) {
                        newFile.setContents(new ByteArrayInputStream(bytes), true, true, null);
                    } else {
                        newFile.create(new ByteArrayInputStream(bytes), true, null);
                    }
                    setInput(new FileEditorInput(newFile));
                    setPartName(newFile.getName());
                    document.markSaved(bytes);
                    setDirty(false);
                } catch (Exception e) {
                    MessageDialog.openError(getSite().getShell(), "Save As Failed", e.getMessage());
                }
            }
        }
    }

    @Override
    public boolean isSaveAsAllowed() {
        return true;
    }

    @Override
    public boolean isDirty() {
        return dirty;
    }

    private void setDirty(boolean value) {
        if (this.dirty != value) {
            this.dirty = value;
            firePropertyChange(IEditorPart.PROP_DIRTY);
        }
    }

    @Override
    public void gotoMarker(IMarker marker) {
        String elementId = marker.getAttribute(BpmnMarkerManager.ATTR_ELEMENT_ID, null);
        if (elementId != null && !elementId.isBlank()) {
            setActivePage(0);
            selectedElementId = elementId;
            if (renderer != null) {
                renderer.selectElement(elementId);
            }
            rebuildPropertiesPanel(elementId);
        }
    }

    @Override
    public <T> T getAdapter(Class<T> adapter) {
        if (IContentOutlinePage.class.equals(adapter)) {
            if (outlinePage == null) {
                outlinePage = new BpmnOutlinePage(document, id -> {
                    selectedElementId = id;
                    if (renderer != null) {
                        renderer.selectElement(id);
                    }
                    rebuildPropertiesPanel(id);
                });
            }
            return adapter.cast(outlinePage);
        }
        return super.getAdapter(adapter);
    }

    @Override
    public void resourceChanged(IResourceChangeEvent event) {
        if (savingInternally || !(getEditorInput() instanceof IFileEditorInput fileInput)) {
            return;
        }
        IFile file = fileInput.getFile();
        IResourceDelta delta = event.getDelta();
        if (delta == null) {
            return;
        }
        IResourceDelta fileDelta = delta.findMember(file.getFullPath());
        if (fileDelta == null) {
            return;
        }
        Display.getDefault().asyncExec(() -> {
            if (fileDelta.getKind() == IResourceDelta.REMOVED) {
                getSite().getPage().closeEditor(this, false);
            } else if ((fileDelta.getFlags() & IResourceDelta.CONTENT) != 0) {
                // External modification detected — never silently overwrite (FR-01)
                boolean reload = MessageDialog.openQuestion(
                        getSite().getShell(),
                        "File Changed Externally",
                        "'" + file.getName() + "' has been modified outside BPMN Studio. Reload from disk?");
                if (reload) {
                    try (InputStream in = file.getContents()) {
                        this.document = BpmnDocument.load(in.readAllBytes());
                        commandStack.clear();
                        setDirty(false);
                        reloadRendererFromDocument();
                        refreshSourceTextFromDocument();
                        runValidation();
                    } catch (Exception ex) {
                        MessageDialog.openError(getSite().getShell(), "Reload Failed", ex.getMessage());
                    }
                }
            }
        });
    }

    @Override
    public void dispose() {
        ResourcesPlugin.getWorkspace().removeResourceChangeListener(this);
        if (renderer != null) {
            renderer.dispose();
        }
        super.dispose();
    }
}
