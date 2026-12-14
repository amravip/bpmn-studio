package com.bpmnstudio.ui.editor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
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
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.resource.ResourceManager;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;

import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.ui.dialogs.SaveAsDialog;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.ide.IGotoMarker;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;

import com.bpmnstudio.core.command.ApplyGraphicalSyncCommand;
import com.bpmnstudio.core.command.CommandStack;
import com.bpmnstudio.core.command.CompositeCommand;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.RenameIdCommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.command.SnapshotCommand;
import com.bpmnstudio.core.layout.DiagramCoverage;
import com.bpmnstudio.core.layout.DiagramLayoutGenerator;
import com.bpmnstudio.core.layout.FreeSpacePlacement;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.ProcessCatalog;
import com.bpmnstudio.core.properties.ReferenceKind;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.validation.ValidationSeverity;
import com.bpmnstudio.core.xml.XmlProblem;
import com.bpmnstudio.renderer.IBpmnRenderer;
import com.bpmnstudio.renderer.SwtBpmnJsRenderer;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.api.RuntimeRegistry;
import com.bpmnstudio.ui.BpmnImages;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.markers.BpmnMarkerManager;
import com.bpmnstudio.ui.java.JavaReferenceValidator;
import com.bpmnstudio.ui.java.JavaTypeSupport;
import com.bpmnstudio.ui.java.JavaTypeSupports;

/**
 * Primary multi-page Eclipse editor for {@code .bpmn} and {@code .bpmn2} files (FR-01..FR-07).
 *
 * <ul>
 *   <li>Page 0: Graphical BPMN 2.0 Canvas with an icon toolbar, a validation summary, the runtime selector and
 *       the Eclipse Forms properties panel.</li>
 *   <li>Page 1: Editable XML Source view with safe synchronization (never overwrites valid DOM on invalid XML).</li>
 * </ul>
 *
 * <p>Transient messages go to the Eclipse status line. Failures use its error slot and are cleared by the next
 * successful action.
 */
public final class BpmnStudioEditor extends MultiPageEditorPart implements IGotoMarker, IResourceChangeListener {

    public static final String EDITOR_ID = "com.bpmnstudio.ui.editor.BpmnStudioEditor";
    public static final QualifiedName PROP_FILE_RUNTIME_ID = new QualifiedName("com.bpmnstudio", "targetRuntimeId");

    private BpmnDocument document;
    private final CommandStack commandStack = new CommandStack();
    private ITargetRuntime activeRuntime;
    private IBpmnRenderer renderer;
    private BpmnOutlinePage outlinePage;
    /** Images owned by the editor; disposed with it. */
    private final LocalResourceManager images = new LocalResourceManager(JFaceResources.getResources());

    private Combo runtimeCombo;
    private ToolItem undoItem;
    private ToolItem redoItem;
    private ToolItem gridItem;
    private IPropertyChangeListener gridPreferenceListener;
    private ValidationSummary validationSummary;
    private PropertiesPanel propertiesPanel;
    private XmlSourceViewer sourceView;
    private Label sourceErrorLabel;
    private Button sourceApplyButton;

    /** Switches between the diagram and the recovery panel; its parent is the diagram page. */
    private StackLayout pageStack;
    private Composite diagramArea;
    private Composite recoveryPanel;
    private Label recoveryProblemLabel;
    private Label recoveryHintLabel;
    /** Set when the file did not load as a diagram; the editor then shows the recovery panel and the raw source. */
    private XmlProblem loadProblem;
    /** The file's text while there is no document (recovery mode), so the XML Source page can show and edit it. */
    private String recoverySourceText;
    /** True after a recovered file was applied as a diagram: it differs from the disk until saved. */
    private boolean recoveredUnsaved;

    /** Info bar above the canvas for a process without diagram layout (or with part of it). */
    private Composite infoBar;
    private Label infoLabel;

    /** Palette entries sent to the canvas, by id, so a created element can be given its entry's defaults. */
    private final Map<String, PaletteEntryDescriptor> paletteDefaults = new HashMap<>();
    private IPartListener partListener;
    private IWorkbenchPage partPage;

    private String runtimeWarning;
    private String selectedElementId;
    private boolean propertiesRefreshPending;
    private CustomTaskDescriptor pendingCustomTask;
    private boolean dirty;
    /** Top of the command stack when the document was last saved or loaded (null for an empty history). */
    private ICommand savePointCommand;
    /** True while the XML Source text has edits that are not yet applied to the document. */
    private boolean sourceDirty;
    /** Page index of the XML Source tab, and the page that was active last (for leaving the tab). */
    private int sourcePageIndex = -1;
    private int lastActivePage;
    private boolean savingInternally;
    private final JavaTypeSupport javaTypes = JavaTypeSupports.create();
    private Job javaCheckJob;
    private int validationGeneration;
    /** Bytes of the file as last read or written by this editor, to ignore events that change nothing. */
    private byte[] lastDiskBytes;
    private boolean syncingSourceText;

    /** Default size of a new custom task, as bpmn-js draws a task. */
    private static final int NEW_TASK_WIDTH = 100;
    private static final int NEW_TASK_HEIGHT = 80;

    private final PropertiesPanel.Host propertyHost = new PropertiesPanel.Host() {
        @Override
        public void apply(ICommand command) {
            applyPropertyCommand(command);
        }

        @Override
        public boolean renameElement(String oldId, String newId) {
            return renameElementId(oldId, newId);
        }

        @Override
        public String askNewName(ReferenceKind kind) {
            return promptForNewName(kind);
        }

        @Override
        public String pickProcess() {
            return browseProcesses();
        }

        @Override
        public void addCustomTask(CustomTaskDescriptor task) {
            pendingCustomTask = task;
            if (renderer != null && document != null) {
                // Placed to the right of the existing shapes, so the new task never lands on top of one.
                FreeSpacePlacement.Centre centre = FreeSpacePlacement.centreFor(document, NEW_TASK_WIDTH, NEW_TASK_HEIGHT);
                renderer.addCustomTask(task.baseBpmnType(), task.name(), centre.x(), centre.y());
            }
        }

        @Override
        public IProject project() {
            return getEditorInput() instanceof IFileEditorInput fileInput ? fileInput.getFile().getProject() : null;
        }
    };

    @Override
    public void init(IEditorSite site, IEditorInput input) throws PartInitException {
        super.init(site, input);
        setPartName(input.getName());
        loadDocumentFromInput(input);
        resolveTargetRuntime();
        discoverProjectResourcesAsync();
        ResourcesPlugin.getWorkspace().addResourceChangeListener(this, IResourceChangeEvent.POST_CHANGE);
        commandStack.addListener(stack -> {
            updateDirty();
            refreshSourceTextFromDocument();
            if (outlinePage != null && document != null) {
                outlinePage.refresh(document);
            }
            updateUndoRedoItems();
            refreshPropertiesPanel(selectedElementId);
            refreshDiagramCoverage();
        });
        // The status line belongs to the editor that is active. A message from this editor must not stay on screen
        // after the user moves to another part.
        partPage = getSite().getPage();
        partListener = new IPartListener() {
            @Override
            public void partDeactivated(IWorkbenchPart part) {
                if (part == BpmnStudioEditor.this) {
                    clearStatusMessages();
                }
            }

            @Override
            public void partActivated(IWorkbenchPart part) {
                // nothing to do: messages are set by actions, not by activation
            }

            @Override
            public void partBroughtToTop(IWorkbenchPart part) {
                // nothing to do
            }

            @Override
            public void partClosed(IWorkbenchPart part) {
                // nothing to do
            }

            @Override
            public void partOpened(IWorkbenchPart part) {
                // nothing to do
            }
        };
        partPage.addPartListener(partListener);
    }

    /**
     * Resource prefix of the edited file's project, for example {@code "/MyProject/"}, matching the names passed to
     * {@link ITargetRuntime#onProjectResource(String, String)}; {@code null} when the input is not a workspace file.
     */
    private String resourceScope() {
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            return "/" + fileInput.getFile().getProject().getName() + "/";
        }
        return null;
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
        String scope = resourceScope();
        ITargetRuntime targetRuntime = activeRuntime;
        Job scanJob = new Job("Discovering BPMN runtime resources") {
            @Override
            protected IStatus run(IProgressMonitor monitor) {
                try {
                    // Rebuild this project's set from what exists now, so a .wid deleted while no editor was open is dropped.
                    targetRuntime.forgetProjectResources(scope);
                    scanDeclarativeFiles(project, targetRuntime, monitor);
                    Display.getDefault().asyncExec(() -> {
                        refreshPropertiesPanel(selectedElementId);
                        pushPaletteEntries();
                    });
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
                    // The full path keeps same-named files in different folders apart; runtimes match on the extension.
                    runtime.onProjectResource(f.getFullPath().toString(), content);
                } catch (Exception ignored) {
                    // never fail editor startup on malformed optional descriptor file
                }
            }
        }
    }

    /**
     * Loads the file. A file that does not load as a diagram (malformed XML, or rejected for security reasons) still
     * opens: the editor enters recovery mode and shows the error with its XML source (see enterRecovery).
     */
    private void loadDocumentFromInput(IEditorInput input) throws PartInitException {
        if (input instanceof IFileEditorInput fileInput) {
            IFile file = fileInput.getFile();
            byte[] bytes;
            try (InputStream in = file.getContents()) {
                bytes = in.readAllBytes();
            } catch (Exception e) {
                throw new PartInitException("Failed to read BPMN 2.0 file '" + file.getName() + "': " + e.getMessage(), e);
            }
            lastDiskBytes = bytes;
            try {
                this.document = BpmnDocument.load(bytes);
                this.loadProblem = null;
            } catch (Exception e) {
                enterRecovery(bytes, e);
            }
        } else {
            throw new PartInitException("Unsupported editor input: " + input.getClass().getName());
        }
    }

    /** Recovery mode: no diagram; the raw text is kept for the XML Source page, and the problem is reported. */
    private void enterRecovery(byte[] bytes, Exception error) {
        this.document = null;
        this.loadProblem = XmlProblem.describe(error);
        this.recoverySourceText = new String(bytes, StandardCharsets.UTF_8);
        this.recoveredUnsaved = false;
    }

    private void resolveTargetRuntime() {
        if (document == null) {
            // Nothing to detect a runtime from until the file parses; the generic runtime is the safe default.
            this.activeRuntime = new GenericBpmnRuntime();
            this.runtimeWarning = null;
            return;
        }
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
        if (GenericBpmnRuntime.ID.equals(workspaceDefault)) {
            // Allow auto-detection when workspace preference is default Generic
            workspaceDefault = null;
        }
        RuntimeRegistry.ResolutionResult result = RuntimeRegistry.getInstance().resolve(
                document,
                new RuntimeRegistry.ResolutionContext(fileOverride, projectSetting, workspaceDefault));
        this.activeRuntime = result.runtime();
        // Shown once the status line exists (see createPages).
        this.runtimeWarning = result.warningMessage();
    }

    @Override
    protected void createPages() {
        createDiagramPage();
        createXmlSourcePage();
        runValidation();
        if (runtimeWarning != null) {
            reportStatus(runtimeWarning);
        }
    }

    private void createDiagramPage() {
        // The page stacks the diagram and the recovery panel; only one is visible at a time (see showDiagramOrRecovery).
        Composite pageRoot = new Composite(getContainer(), SWT.NONE);
        pageStack = new StackLayout();
        pageRoot.setLayout(pageStack);

        Composite root = new Composite(pageRoot, SWT.NONE);
        root.setLayout(new GridLayout(1, false));
        diagramArea = root;

        createToolbarRow(root);
        createInfoBar(root);

        // Split canvas + contextual properties panel
        SashForm sash = new SashForm(root, SWT.HORIZONTAL);
        sash.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Composite canvasHost = new Composite(sash, SWT.BORDER);
        renderer = new SwtBpmnJsRenderer();
        renderer.createControl(canvasHost, new IBpmnRenderer.Listener() {
            @Override
            public void onRendererReady() {
                Display.getDefault().asyncExec(() -> {
                    renderer.setDarkTheme(darkCanvas());
                    if (document != null && document.isGraphicalReadOnly()) {
                        renderer.setReadOnly(true, document.getGraphicalReadOnlyReason());
                    }
                    reloadRendererFromDocument();
                });
            }

            @Override
            public void onSelectionChanged(List<IBpmnRenderer.SelectedElement> selection) {
                Display.getDefault().asyncExec(() -> refreshPropertiesPanel(
                        selection.isEmpty() ? null : selection.get(0).id()));
            }

            @Override
            public void onDiagramXmlChanged(String rendererXml) {
                Display.getDefault().asyncExec(() -> {
                    try {
                        commandStack.execute(new ApplyGraphicalSyncCommand(document, rendererXml));
                        runValidation();
                    } catch (Exception ex) {
                        reportError("Preservation guard: " + ex.getMessage());
                        MessageDialog.openWarning(getSite().getShell(), "XML Preservation Guard", ex.getMessage());
                        reloadRendererFromDocument();
                    }
                });
            }

            @Override
            public void onRendererError(String message) {
                Display.getDefault().asyncExec(() -> reportError("Renderer: " + message));
            }

            @Override
            public void onCustomTaskCreated(String elementId, String paletteEntryId) {
                // The canvas sends the diagram first, so the element exists by the time this runs. The defaults are
                // a second undoable step, right after the step that added the element.
                Display.getDefault().asyncExec(() -> {
                    if (paletteEntryId != null) {
                        PaletteEntryDescriptor entry = paletteDefaults.get(paletteEntryId);
                        if (entry == null) {
                            reportError("Could not apply the custom task defaults: the palette entry is no longer available.");
                            return;
                        }
                        applyCustomTaskDefaults(elementId, entry.label(), entry.defaultAttributes(),
                                customTaskById(entry.customTaskId()));
                        return;
                    }
                    CustomTaskDescriptor task = pendingCustomTask;
                    pendingCustomTask = null;
                    if (task != null) {
                        applyCustomTaskDefaults(elementId, task.name(), task.defaultAttributes(), task);
                    }
                });
            }

            @Override
            public void onUndoRequested() {
                Display.getDefault().asyncExec(BpmnStudioEditor.this::undoAction);
            }

            @Override
            public void onRedoRequested() {
                Display.getDefault().asyncExec(BpmnStudioEditor.this::redoAction);
            }
        });

        applyGridPreference();
        IPreferenceStore preferences = preferenceStore();
        if (preferences != null) {
            gridPreferenceListener = event -> {
                if (BpmnUiActivator.PREF_SHOW_GRID.equals(event.getProperty())) {
                    applyGridPreference();
                } else if (BpmnUiActivator.PREF_CANVAS_THEME.equals(event.getProperty()) && renderer != null) {
                    renderer.setDarkTheme(darkCanvas());
                }
            };
            preferences.addPropertyChangeListener(gridPreferenceListener);
        }

        propertiesPanel = new PropertiesPanel(sash, images, propertyHost);
        propertiesPanel.setResourceScope(resourceScope());
        sash.setWeights(66, 34);
        refreshPropertiesPanel(null);
        pushPaletteEntries();

        recoveryPanel = createRecoveryPanel(pageRoot);
        showDiagramOrRecovery();
        refreshDiagramCoverage();

        int idx = addPage(pageRoot);
        setPageText(idx, "Diagram");
    }

    /**
     * Shows the diagram, or in recovery mode the panel that explains why the file did not open and offers the XML
     * source and the text editor.
     */
    private void showDiagramOrRecovery() {
        if (pageStack == null) {
            return;
        }
        boolean recovering = document == null;
        pageStack.topControl = recovering ? recoveryPanel : diagramArea;
        Composite host = diagramArea.getParent();
        host.layout(true, true);
        refreshRecoveryPanel();
    }

    /** The panel for a file that does not open as a diagram. Its text follows the problem's kind (see XmlProblem). */
    private Composite createRecoveryPanel(Composite parent) {
        Composite panel = new Composite(parent, SWT.NONE);
        GridLayout layout = new GridLayout(1, false);
        layout.marginWidth = 32;
        layout.marginHeight = 32;
        layout.verticalSpacing = 12;
        panel.setLayout(layout);

        Composite headline = new Composite(panel, SWT.NONE);
        headline.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        GridLayout headlineLayout = new GridLayout(2, false);
        headlineLayout.marginWidth = 0;
        headlineLayout.marginHeight = 0;
        headlineLayout.horizontalSpacing = 8;
        headline.setLayout(headlineLayout);
        Label icon = new Label(headline, SWT.NONE);
        icon.setImage(PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJS_ERROR_TSK));
        icon.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false));
        Label title = new Label(headline, SWT.WRAP);
        title.setText("This BPMN file could not be opened as a diagram.");
        title.setFont(JFaceResources.getFontRegistry().getBold(JFaceResources.DIALOG_FONT));
        title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        recoveryProblemLabel = new Label(panel, SWT.WRAP);
        recoveryProblemLabel.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        recoveryHintLabel = new Label(panel, SWT.WRAP);
        recoveryHintLabel.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

        Composite buttons = new Composite(panel, SWT.NONE);
        buttons.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false));
        GridLayout buttonLayout = new GridLayout(2, false);
        buttonLayout.marginWidth = 0;
        buttonLayout.marginHeight = 0;
        buttons.setLayout(buttonLayout);
        Button showSource = new Button(buttons, SWT.PUSH);
        showSource.setText("Show in XML Source");
        showSource.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                showProblemInXmlSource();
            }
        });
        Button openText = new Button(buttons, SWT.PUSH);
        openText.setText("Open with Text Editor");
        openText.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                openWithTextEditor();
            }
        });
        return panel;
    }

    private void refreshRecoveryPanel() {
        if (recoveryProblemLabel == null || recoveryProblemLabel.isDisposed() || loadProblem == null) {
            return;
        }
        String where = loadProblem.location();
        recoveryProblemLabel.setText((where.isEmpty() ? "" : "At " + where + ": ") + loadProblem.message());
        recoveryHintLabel.setText(loadProblem.repairable()
                ? "Fix the XML on the XML Source page, then choose Apply XML Source to Diagram. The file on disk "
                        + "does not change until you save."
                : "BPMN Studio does not edit this file as a diagram because it was rejected for security reasons. "
                        + "Its XML can still be viewed on the XML Source page.");
        recoveryProblemLabel.getParent().layout(true, true);
        showLoadProblemInSource();
    }

    /** Recovery mode on the XML Source page: the status names the problem, and its line is marked in the text. */
    private void showLoadProblemInSource() {
        if (loadProblem == null || sourceErrorLabel == null || sourceErrorLabel.isDisposed()) {
            return;
        }
        String where = loadProblem.location();
        String problem = (where.isEmpty() ? "" : "At " + where + ": ") + loadProblem.message();
        sourceErrorLabel.setText(loadProblem.repairable()
                ? "Invalid XML, so the file is not shown as a diagram. " + problem
                : "Read-only: rejected for security reasons. " + problem);
        sourceErrorLabel.setToolTipText(problem);
        sourceErrorLabel.getParent().layout(true, true);
        if (sourceView != null && loadProblem.line() > 0) {
            sourceView.markProblemLine(loadProblem.line());
        }
    }

    /** Shows the XML Source page and, when the parser reported a position, moves the caret to it. */
    private void showProblemInXmlSource() {
        setActivePage(sourcePageIndex);
        if (sourceView != null && loadProblem != null && loadProblem.line() > 0) {
            sourceView.revealLine(loadProblem.line(), Math.max(1, loadProblem.column()));
        }
    }

    private void openWithTextEditor() {
        if (!(getEditorInput() instanceof IFileEditorInput fileInput)) {
            return;
        }
        try {
            IDE.openEditor(getSite().getPage(), fileInput.getFile(), "org.eclipse.ui.DefaultTextEditor");
        } catch (PartInitException ex) {
            reportError("Could not open the file in the text editor: " + ex.getMessage());
        }
    }

    /**
     * The info bar above the canvas: a process without diagram layout, or with only part of it, gets a one-click
     * "Generate Layout" (the same undoable command as the toolbar button). Hidden when nothing is missing.
     */
    private void createInfoBar(Composite root) {
        infoBar = new Composite(root, SWT.BORDER);
        GridLayout layout = new GridLayout(3, false);
        layout.marginWidth = 8;
        layout.marginHeight = 4;
        layout.horizontalSpacing = 8;
        infoBar.setLayout(layout);
        GridData barData = new GridData(SWT.FILL, SWT.CENTER, true, false);
        infoBar.setLayoutData(barData);
        Label icon = new Label(infoBar, SWT.NONE);
        icon.setImage(PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJS_INFO_TSK));
        icon.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        infoLabel = new Label(infoBar, SWT.NONE);
        infoLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        Button generate = new Button(infoBar, SWT.PUSH);
        generate.setText("Generate Layout");
        generate.setToolTipText("Create the missing diagram shapes (undoable)");
        generate.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                repairLayoutAction();
            }
        });
        barData.exclude = true;
        infoBar.setVisible(false);
    }

    /** Shows the info bar with the coverage message, or hides it when the diagram layout is complete. */
    private void refreshDiagramCoverage() {
        if (infoBar == null || infoBar.isDisposed()) {
            return;
        }
        String message = null;
        if (document != null && !document.isGraphicalReadOnly()) {
            DiagramCoverage coverage = DiagramCoverage.of(document);
            message = switch (coverage.status()) {
                case NONE -> "This process has no diagram layout.";
                case PARTIAL -> coverage.missing() + (coverage.missing() == 1
                        ? " element has no shape in the diagram." : " elements have no shape in the diagram.");
                case COMPLETE -> null;
            };
        }
        boolean show = message != null;
        if (show) {
            infoLabel.setText(message);
        }
        if (infoBar.getVisible() != show) {
            infoBar.setVisible(show);
            ((GridData) infoBar.getLayoutData()).exclude = !show;
            infoBar.getParent().layout(true, true);
        }
    }

    /** Canvas palette entries for the active runtime and this project; also remembers them for created elements. */
    private List<IBpmnRenderer.PaletteEntry> canvasPaletteEntries() {
        paletteDefaults.clear();
        List<IBpmnRenderer.PaletteEntry> entries = new ArrayList<>();
        if (activeRuntime == null) {
            return entries;
        }
        for (PaletteEntryDescriptor entry : activeRuntime.getPaletteEntries(resourceScope())) {
            paletteDefaults.put(entry.id(), entry);
            entries.add(new IBpmnRenderer.PaletteEntry(entry.id(), entry.group(), entry.label(), entry.bpmnLocalName()));
        }
        return entries;
    }

    /** Sends the custom task palette to the canvas. Call on the UI thread; the canvas applies it once it is ready. */
    private void pushPaletteEntries() {
        if (renderer != null) {
            renderer.setPaletteEntries(canvasPaletteEntries());
        }
    }

    /** Icon toolbar (edit, view, layout, export groups), validation summary, and the runtime selector. */
    private void createToolbarRow(Composite root) {
        Composite row = new Composite(root, SWT.NONE);
        row.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout rowLayout = new GridLayout(5, false);
        rowLayout.marginWidth = 4;
        rowLayout.marginHeight = 2;
        row.setLayout(rowLayout);

        ToolBar bar = new ToolBar(row, SWT.FLAT | SWT.HORIZONTAL);
        bar.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        addTool(bar, "validate", "Validate", this::runValidation);
        new ToolItem(bar, SWT.SEPARATOR);
        undoItem = addTool(bar, "undo", "Undo", this::undoAction);
        redoItem = addTool(bar, "redo", "Redo", this::redoAction);
        new ToolItem(bar, SWT.SEPARATOR);
        addTool(bar, "zoom_in", "Zoom in", () -> zoomRenderer("in"));
        addTool(bar, "zoom_out", "Zoom out", () -> zoomRenderer("out"));
        addTool(bar, "fit", "Fit diagram to window", () -> zoomRenderer("fit"));
        addTool(bar, "actual_size", "Actual size (100%)", () -> zoomRenderer("reset"));
        createGridItem(bar);
        new ToolItem(bar, SWT.SEPARATOR);
        addTool(bar, "layout", "Generate or repair diagram layout (BPMNDI)", this::repairLayoutAction);
        new ToolItem(bar, SWT.SEPARATOR);
        createExportItem(bar);

        Composite spacer = new Composite(row, SWT.NONE);
        spacer.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        validationSummary = new ValidationSummary(row, images, this::openProblemsView);

        Label rtLabel = new Label(row, SWT.NONE);
        rtLabel.setText("Runtime:");
        rtLabel.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        rtLabel.setForeground(JFaceResources.getColorRegistry().get(JFacePreferences.QUALIFIER_COLOR));

        runtimeCombo = new Combo(row, SWT.DROP_DOWN | SWT.READ_ONLY);
        runtimeCombo.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));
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
        updateUndoRedoItems();
    }

    /** Background grid toggle. The choice is a preference, so every open editor follows it. */
    private void createGridItem(ToolBar bar) {
        gridItem = new ToolItem(bar, SWT.CHECK);
        ImageDescriptor descriptor = BpmnImages.toolbar("grid");
        gridItem.setImage(images.createImage(descriptor));
        gridItem.setDisabledImage(images.createImage(ImageDescriptor.createWithFlags(descriptor, SWT.IMAGE_DISABLE)));
        gridItem.setToolTipText("Show grid");
        gridItem.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                setGridPreference(gridItem.getSelection());
            }
        });
    }

    private static IPreferenceStore preferenceStore() {
        return BpmnUiActivator.getDefault() == null ? null : BpmnUiActivator.getDefault().getPreferenceStore();
    }

    private void setGridPreference(boolean show) {
        IPreferenceStore store = preferenceStore();
        if (store == null) {
            return;
        }
        store.setValue(BpmnUiActivator.PREF_SHOW_GRID, show);
        if (store instanceof IPersistentPreferenceStore persistent) {
            try {
                persistent.save();
            } catch (IOException ex) {
                reportError("Could not save the grid preference: " + ex.getMessage());
            }
        }
    }

    /**
     * Whether the canvas should use dark colours. "Match Eclipse theme" (the default) reads the editor's own
     * background, which the active Eclipse theme styles, so it works for any dark theme without an e4 dependency.
     */
    private boolean darkCanvas() {
        IPreferenceStore store = preferenceStore();
        String choice = store == null ? BpmnUiActivator.CANVAS_THEME_AUTO
                : store.getString(BpmnUiActivator.PREF_CANVAS_THEME);
        if (BpmnUiActivator.CANVAS_THEME_DARK.equals(choice)) {
            return true;
        }
        if (BpmnUiActivator.CANVAS_THEME_LIGHT.equals(choice)) {
            return false;
        }
        Composite container = getContainer();
        if (container == null || container.isDisposed()) {
            return false;
        }
        org.eclipse.swt.graphics.RGB bg = container.getBackground().getRGB();
        // Relative luminance (sRGB weights); below the midpoint the theme is dark.
        double luminance = (0.2126 * bg.red + 0.7152 * bg.green + 0.0722 * bg.blue) / 255.0;
        return luminance < 0.5;
    }

    /** Brings the toolbar item and the canvas in line with the grid preference (also called on every change). */
    private void applyGridPreference() {
        IPreferenceStore store = preferenceStore();
        boolean show = store == null || store.getBoolean(BpmnUiActivator.PREF_SHOW_GRID);
        if (gridItem != null && !gridItem.isDisposed()) {
            gridItem.setSelection(show);
        }
        if (renderer != null) {
            renderer.setGridVisible(show);
        }
    }

    private ToolItem addTool(ToolBar bar, String icon, String tooltip, Runnable action) {
        ToolItem item = new ToolItem(bar, SWT.PUSH);
        ImageDescriptor descriptor = BpmnImages.toolbar(icon);
        item.setImage(images.createImage(descriptor));
        item.setDisabledImage(images.createImage(ImageDescriptor.createWithFlags(descriptor, SWT.IMAGE_DISABLE)));
        item.setToolTipText(tooltip);
        item.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                action.run();
            }
        });
        return item;
    }

    /** Export as a drop-down: the main part exports SVG, the arrow offers SVG or PNG. */
    private void createExportItem(ToolBar bar) {
        ToolItem export = new ToolItem(bar, SWT.DROP_DOWN);
        ImageDescriptor descriptor = BpmnImages.toolbar("export");
        export.setImage(images.createImage(descriptor));
        export.setDisabledImage(images.createImage(ImageDescriptor.createWithFlags(descriptor, SWT.IMAGE_DISABLE)));
        export.setToolTipText("Export diagram as SVG or PNG");
        Menu exportMenu = new Menu(bar.getShell(), SWT.POP_UP);
        bar.addDisposeListener(e -> exportMenu.dispose());
        MenuItem svgItem = new MenuItem(exportMenu, SWT.PUSH);
        svgItem.setText("Export as SVG…");
        svgItem.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                exportSvgAction();
            }
        });
        MenuItem pngItem = new MenuItem(exportMenu, SWT.PUSH);
        pngItem.setText("Export as PNG…");
        pngItem.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                exportPngAction();
            }
        });
        export.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (e.detail == SWT.ARROW) {
                    Rectangle b = export.getBounds();
                    Point p = bar.toDisplay(b.x, b.y + b.height);
                    exportMenu.setLocation(p);
                    exportMenu.setVisible(true);
                } else {
                    exportSvgAction();
                }
            }
        });
    }

    private void undoAction() {
        if (commandStack.canUndo()) {
            commandStack.undo();
            reloadRendererFromDocument(true);
            runValidation();
        }
    }

    private void redoAction() {
        if (commandStack.canRedo()) {
            commandStack.redo();
            reloadRendererFromDocument(true);
            runValidation();
        }
    }

    private void updateUndoRedoItems() {
        if (undoItem == null || undoItem.isDisposed()) {
            return;
        }
        undoItem.setEnabled(commandStack.canUndo());
        undoItem.setToolTipText(withLabel("Undo", commandStack.getUndoLabel()));
        redoItem.setEnabled(commandStack.canRedo());
        redoItem.setToolTipText(withLabel("Redo", commandStack.getRedoLabel()));
    }

    private static String withLabel(String action, String commandLabel) {
        return commandLabel == null || commandLabel.isBlank() ? action : action + " " + commandLabel;
    }

    private void zoomRenderer(String action) {
        if (renderer != null) {
            renderer.zoom(action);
        }
    }

    /**
     * The custom task's default attributes are set as one undoable step, so undo removes them together. The element
     * itself was added by the canvas step before it.
     */
    private void applyCustomTaskDefaults(String elementId, String taskName, Map<String, String> defaultAttributes,
                                         CustomTaskDescriptor descriptor) {
        if (document == null) {
            return;
        }
        if (document.findElementById(elementId) == null) {
            reportError("Could not apply " + taskName + " defaults: the new element was not found.");
            return;
        }
        Map<String, String> vendorNs = activeRuntime.getVendorNamespaces();
        List<ICommand> defaults = new ArrayList<>();
        for (Map.Entry<String, String> attr : defaultAttributes.entrySet()) {
            String qName = attr.getKey();
            String nsUri = null;
            String local = qName;
            int colon = qName.indexOf(':');
            if (colon > 0) {
                String prefix = qName.substring(0, colon);
                nsUri = vendorNs.get(prefix);
                local = qName.substring(colon + 1);
            }
            defaults.add(new SetAttributeCommand(document, elementId, nsUri, qName, local, attr.getValue()));
        }
        try {
            // The runtime's content (for example data inputs and outputs) joins the same undo step.
            if (descriptor != null) {
                ICommand initializer = activeRuntime.customTaskInitializer(document, elementId, descriptor);
                if (initializer != null) {
                    defaults.add(initializer);
                }
            }
            if (!defaults.isEmpty()) {
                commandStack.execute(new CompositeCommand("Set " + taskName + " defaults", defaults));
            }
        } catch (RuntimeException ex) {
            reportError("Could not apply " + taskName + " defaults: " + ex.getMessage());
            return;
        }
        runValidation();
        refreshPropertiesPanel(elementId);
    }

    /** The custom task with this id in the active runtime and project scope, or null when it is not available. */
    private CustomTaskDescriptor customTaskById(String customTaskId) {
        if (customTaskId == null || customTaskId.isBlank() || activeRuntime == null) {
            return null;
        }
        for (CustomTaskDescriptor task : activeRuntime.getCustomTasks(resourceScope())) {
            if (customTaskId.equals(task.id())) {
                return task;
            }
        }
        return null;
    }

    private void repairLayoutAction() {
        if (document == null) {
            return;
        }
        try {
            // Dry run on a copy, so a file that is already complete gets no undo entry and no dirty state.
            if (DiagramLayoutGenerator.generateMissingDi(BpmnDocument.fromString(document.toXmlString())) == 0) {
                reportStatus("All process elements already have BPMNDI geometry.");
                return;
            }
            int[] generated = new int[1];
            commandStack.execute(new SnapshotCommand("Generate diagram layout", document,
                    () -> generated[0] = DiagramLayoutGenerator.generateMissingDi(document)));
            reloadRendererFromDocument(true);
            refreshSourceTextFromDocument();
            runValidation();
            reportStatus("Generated " + generated[0] + " missing BPMNDI elements.");
        } catch (Exception ex) {
            reportError("Layout generation failed: " + ex.getMessage());
        }
    }

    private void createXmlSourcePage() {
        Composite container = new Composite(getContainer(), SWT.NONE);
        container.setLayout(new GridLayout(1, false));

        Composite bar = new Composite(container, SWT.NONE);
        bar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        bar.setLayout(new GridLayout(2, false));

        sourceApplyButton = new Button(bar, SWT.PUSH);
        sourceApplyButton.setText("Apply XML Source to Diagram");
        sourceApplyButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                boolean recovering = document == null;
                String error = applySourceEdits();
                if (error == null && recovering && document != null) {
                    // The file now opens as a diagram: show it, as the user expects after a successful apply.
                    Display.getDefault().asyncExec(() -> {
                        if (getContainer() != null && !getContainer().isDisposed()) {
                            setActivePage(0);
                        }
                    });
                }
            }
        });

        sourceErrorLabel = new Label(bar, SWT.NONE);
        sourceErrorLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        sourceErrorLabel.setText("Source synchronized with diagram.");

        // A syntax-coloured source view with line numbers. The dark or light palette follows the editor background.
        sourceView = new XmlSourceViewer(container, darkCanvas());
        sourceView.getControl().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        refreshSourceTextFromDocument();
        setSourceEditable(loadProblem == null || loadProblem.repairable());
        showLoadProblemInSource();
        // Typing is a change: mark the editor dirty so Save and close cannot silently drop it.
        sourceView.addChangeListener(() -> {
            if (syncingSourceText) {
                return;
            }
            sourceDirty = true;
            sourceErrorLabel.setText("Unapplied XML changes. Apply them, or save to apply them.");
            updateDirty();
        });

        sourcePageIndex = addPage(container);
        setPageText(sourcePageIndex, "XML Source");
    }

    /**
     * Applies the XML Source text as one undoable step. Returns null on success, or the error message when the XML
     * is invalid; in that case the diagram and the text are both left as they were.
     */
    private String applySourceEdits() {
        if (sourceView == null || sourceView.getControl().isDisposed()) {
            return null;
        }
        String text = sourceView.getText();
        if (document == null) {
            return applyRecoveredSource(text);
        }
        // The command stack listener refreshes the source text after the apply; it must not be skipped, and the
        // text must not be overwritten while the change is still pending.
        sourceDirty = false;
        try {
            if (text.equals(document.toXmlString())) {
                // Typed and then undone by hand: nothing to apply, and no empty undo step.
                sourceErrorLabel.setText("Source synchronized with diagram.");
                updateDirty();
                return null;
            }
        } catch (IOException ignored) {
            // fall through to a normal apply
        }
        try {
            // Invalid XML throws before mutating in-memory DOM (FR-04)
            commandStack.execute(new SnapshotCommand("Edit XML Source", document,
                    () -> document.replaceFromSourceXml(text)));
        } catch (Exception ex) {
            sourceDirty = true;
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            sourceErrorLabel.setText("Invalid XML (diagram kept intact): " + message);
            updateDirty();
            return message;
        }
        sourceErrorLabel.setText("XML Source valid and synced to diagram.");
        reloadRendererFromDocument();
        runValidation();
        if (outlinePage != null) {
            outlinePage.refresh(document);
        }
        return null;
    }

    /**
     * Recovery mode: the edited text becomes the diagram if it parses now. The file is not on disk yet, so the editor
     * stays dirty until it is saved. On failure the recovery panel shows the new problem and nothing else changes.
     */
    private String applyRecoveredSource(String text) {
        BpmnDocument parsed;
        try {
            parsed = BpmnDocument.load(text.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            loadProblem = XmlProblem.describe(ex);
            recoverySourceText = text;
            sourceDirty = true;
            sourceErrorLabel.setText("Invalid XML (the file is not shown as a diagram yet): " + message);
            setSourceEditable(loadProblem.repairable());
            refreshRecoveryPanel();
            updateDirty();
            return message;
        }
        this.document = parsed;
        this.loadProblem = null;
        this.recoverySourceText = null;
        this.sourceDirty = false;
        this.recoveredUnsaved = true;
        setSourceEditable(true);
        resolveTargetRuntime();
        sourceErrorLabel.setText("XML Source valid and shown as a diagram. Save to keep it.");
        sourceErrorLabel.setToolTipText(null);
        showDiagramOrRecovery();
        reloadRendererFromDocument();
        refreshSourceTextFromDocument();
        runValidation();
        pushPaletteEntries();
        refreshDiagramCoverage();
        updateUndoRedoItems();
        refreshPropertiesPanel(null);
        if (outlinePage != null) {
            outlinePage.refresh(document);
        }
        updateDirty();
        return null;
    }

    /** Read-only for a file rejected for security reasons: its source may be viewed, but not applied. */
    private void setSourceEditable(boolean editable) {
        if (sourceView != null && !sourceView.getControl().isDisposed()) {
            sourceView.setEditable(editable);
        }
        if (sourceApplyButton != null && !sourceApplyButton.isDisposed()) {
            sourceApplyButton.setEnabled(editable);
        }
    }

    /** Lets the status line show no message from this editor once the user has moved to another part. */
    private void clearStatusMessages() {
        IStatusLineManager line = statusLine();
        if (line != null) {
            line.setErrorMessage(null);
            line.setMessage(null);
        }
    }

    @Override
    protected void pageChange(int newPageIndex) {
        // Leaving the XML Source tab applies its pending text. Invalid text must not stay pending while the user
        // edits the diagram: applying it later would overwrite those edits. So the user fixes it or discards it.
        if (sourceDirty && lastActivePage == sourcePageIndex && newPageIndex != sourcePageIndex) {
            String error = applySourceEdits();
            if (error != null) {
                int choice = new MessageDialog(getSite().getShell(), "Invalid XML Source", null,
                        "The XML Source has an error, so it was not applied to the diagram:\n\n" + error
                                + "\n\nFix the XML, or discard your XML changes and go back to the last valid version.",
                        MessageDialog.ERROR, 0, "Fix XML", "Discard XML Changes").open();
                if (choice == 1) {
                    sourceDirty = false;
                    refreshSourceTextFromDocument();
                    sourceErrorLabel.setText("XML changes discarded. Source synchronized with diagram.");
                    updateDirty();
                } else {
                    // Switch back once this page change has finished; switching inside it would re-enter it.
                    lastActivePage = newPageIndex;
                    super.pageChange(newPageIndex);
                    getSite().getShell().getDisplay().asyncExec(() -> {
                        if (getContainer() != null && !getContainer().isDisposed()) {
                            setActivePage(sourcePageIndex);
                            sourceView.setFocus();
                        }
                    });
                    return;
                }
            }
        }
        lastActivePage = newPageIndex;
        super.pageChange(newPageIndex);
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
        reportStatus("Active profile: " + newRuntime.getName() + " (non-destructive switch)");
        refreshPropertiesPanel(selectedElementId);
        pushPaletteEntries();
        runValidation();
    }

    /**
     * The single entry point for properties panel updates. Calls are coalesced: several requests in one event
     * loop turn produce one refresh that reads the latest selection, so the panel never rebuilds twice.
     */
    private void refreshPropertiesPanel(String elementId) {
        selectedElementId = elementId;
        if (propertiesRefreshPending) {
            return;
        }
        propertiesRefreshPending = true;
        Display.getDefault().asyncExec(() -> {
            propertiesRefreshPending = false;
            if (propertiesPanel != null && !propertiesPanel.isDisposed() && document != null
                    && activeRuntime != null) {
                propertiesPanel.show(document, activeRuntime, selectedElementId);
            }
        });
    }

    /**
     * Applies a property command, then refreshes the canvas and validation. The panel refreshes through the
     * command stack listener. A null command (an unchanged value) does nothing.
     */
    private void applyPropertyCommand(ICommand command) {
        if (command == null) {
            return;
        }
        try {
            commandStack.execute(command);
        } catch (RuntimeException ex) {
            reportError("Property change rejected: " + ex.getMessage());
            refreshPropertiesPanel(selectedElementId);
            return;
        }
        clearStatusError();
        reloadRendererFromDocument(true);
        runValidation();
    }

    private boolean renameElementId(String oldId, String newId) {
        try {
            commandStack.execute(new RenameIdCommand(document, oldId, newId));
        } catch (Exception ex) {
            reportError("ID rename rejected: " + ex.getMessage());
            return false;
        }
        clearStatusError();
        reloadRendererFromDocument(true);
        runValidation();
        refreshPropertiesPanel(newId);
        return true;
    }

    // ================================================================ status line

    private IStatusLineManager statusLine() {
        IEditorSite site = getEditorSite();
        return site == null ? null : site.getActionBars().getStatusLineManager();
    }

    /** A transient message. Clears any error from an earlier failed action. */
    private void reportStatus(String message) {
        IStatusLineManager line = statusLine();
        if (line != null) {
            line.setErrorMessage(null);
            line.setMessage(message);
        }
    }

    private void reportError(String message) {
        IStatusLineManager line = statusLine();
        if (line != null) {
            line.setErrorMessage(message);
        }
    }

    private void clearStatusError() {
        IStatusLineManager line = statusLine();
        if (line != null) {
            line.setErrorMessage(null);
        }
    }

    private void openProblemsView() {
        try {
            getSite().getPage().showView(IPageLayout.ID_PROBLEM_VIEW);
        } catch (PartInitException ex) {
            reportError("Could not open the Problems view: " + ex.getMessage());
        }
    }

    // ================================================================ dialogs and workspace queries

    /** A process found while scanning the workspace, with its project-relative location. */
    private record ProcessEntry(Choice choice, String location) {
        String display() {
            return PropertiesPanel.referenceLabel(choice) + " — " + location;
        }
    }

    private String promptForNewName(ReferenceKind kind) {
        InputDialog dialog = new InputDialog(getSite().getShell(), "New " + kind.elementName(),
                "Name for the new " + kind.elementName() + ":", "",
                value -> value == null || value.isBlank() ? "Enter a name." : null);
        if (dialog.open() != Window.OK) {
            return null;
        }
        return dialog.getValue().trim();
    }

    /**
     * Lists processes from every .bpmn/.bpmn2 file in the workspace (derived resources skipped) and returns
     * the id of the one picked, or null. Files are only read and parsed; nothing is executed or fetched.
     */
    private String browseProcesses() {
        List<ProcessEntry> entries = new ArrayList<>();
        try {
            new ProgressMonitorDialog(getSite().getShell()).run(true, true, monitor -> {
                monitor.beginTask("Scanning workspace for BPMN processes", IProgressMonitor.UNKNOWN);
                try {
                    ResourcesPlugin.getWorkspace().getRoot().accept((IResource resource) -> {
                        if (monitor.isCanceled()) {
                            return false;
                        }
                        if (resource.isDerived()) {
                            return false;
                        }
                        if (resource instanceof IFile file && isBpmnFile(file)) {
                            monitor.subTask(file.getFullPath().toString());
                            byte[] bytes;
                            try (InputStream in = file.getContents()) {
                                bytes = in.readAllBytes();
                            } catch (IOException ex) {
                                return true;
                            }
                            String location = file.getProject().getName() + "/" + file.getProjectRelativePath();
                            for (Choice choice : ProcessCatalog.readProcesses(bytes)) {
                                entries.add(new ProcessEntry(choice, location));
                            }
                        }
                        return true;
                    }, IResource.DEPTH_INFINITE, IResource.NONE);
                } catch (CoreException ex) {
                    throw new InvocationTargetException(ex);
                } finally {
                    monitor.done();
                }
            });
        } catch (InvocationTargetException ex) {
            reportError("Workspace scan failed: " + ex.getMessage());
            return null;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return null;
        }
        if (entries.isEmpty()) {
            MessageDialog.openInformation(getSite().getShell(), "Browse Processes",
                    "No BPMN processes were found in the workspace.");
            return null;
        }
        ElementListSelectionDialog dialog = new ElementListSelectionDialog(getSite().getShell(),
                new LabelProvider() {
                    @Override
                    public String getText(Object element) {
                        return ((ProcessEntry) element).display();
                    }
                });
        dialog.setTitle("Browse Processes");
        dialog.setMessage("Select the process to call (calledElement):");
        dialog.setElements(entries.toArray());
        dialog.setMultipleSelection(false);
        if (dialog.open() != Window.OK) {
            return null;
        }
        Object[] result = dialog.getResult();
        return result == null || result.length == 0 ? null : ((ProcessEntry) result[0]).choice().value();
    }

    private static boolean isBpmnFile(IFile file) {
        String ext = file.getFileExtension();
        return "bpmn".equalsIgnoreCase(ext) || "bpmn2".equalsIgnoreCase(ext);
    }

    private void runValidation() {
        publishParseProblem();
        if (document == null) {
            return;
        }
        List<ValidationIssue> issues = RuntimeRegistry.getInstance().validateAll(document, activeRuntime);
        publishIssues(issues);
        scheduleJavaReferenceCheck(issues);
    }

    /** Keeps the Problems marker for a file that does not parse in step with the editor's state. */
    private void publishParseProblem() {
        if (getEditorInput() instanceof IFileEditorInput fileInput) {
            try {
                BpmnMarkerManager.updateParseProblem(fileInput.getFile(), document == null ? loadProblem : null);
            } catch (CoreException ignored) {
                // the marker is advisory; the recovery panel shows the same problem
            }
        }
    }

    private void publishIssues(List<ValidationIssue> issues) {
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
        if (validationSummary != null) {
            long errors = issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).count();
            long warnings = issues.stream().filter(i -> i.severity() == ValidationSeverity.WARNING).count();
            validationSummary.update((int) errors, (int) warnings);
        }
        if (propertiesPanel != null && !propertiesPanel.isDisposed()) {
            propertiesPanel.setIssues(issues);
        }
    }

    /**
     * Checks delegate and listener classes against the Java build path off the UI thread (type hierarchies can
     * be slow) and then republishes the issues with the results added, unless the document changed meanwhile.
     */
    private void scheduleJavaReferenceCheck(List<ValidationIssue> baseIssues) {
        if (!(getEditorInput() instanceof IFileEditorInput fileInput) || activeRuntime == null) {
            return;
        }
        if (javaCheckJob != null) {
            javaCheckJob.cancel();
        }
        BpmnDocument checked = document;
        ITargetRuntime runtime = activeRuntime;
        int generation = ++validationGeneration;
        String snapshot;
        try {
            snapshot = checked.toXmlString();
        } catch (IOException e) {
            return;
        }
        Job job = Job.create("Checking Java classes referenced by " + fileInput.getName(), monitor -> {
            List<ValidationIssue> javaIssues;
            try {
                javaIssues = JavaReferenceValidator.check(fileInput.getFile().getProject(), runtime,
                        BpmnDocument.fromString(snapshot), javaTypes);
            } catch (IOException e) {
                return;
            }
            if (javaIssues.isEmpty() || monitor.isCanceled()) {
                return;
            }
            Display display = getSite().getShell().getDisplay();
            display.asyncExec(() -> {
                if (generation == validationGeneration && checked == document && !display.isDisposed()) {
                    List<ValidationIssue> all = new ArrayList<>(baseIssues);
                    all.addAll(javaIssues);
                    publishIssues(all);
                }
            });
        });
        job.setSystem(true);
        job.setPriority(Job.DECORATE);
        javaCheckJob = job;
        job.schedule(150);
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
            renderer.requestSvgExport(svg -> Display.getDefault().asyncExec(() -> {
                try {
                    Files.writeString(Path.of(targetPath), svg, StandardCharsets.UTF_8);
                    reportStatus("Exported sanitized SVG to " + targetPath);
                } catch (IOException ex) {
                    MessageDialog.openError(getSite().getShell(), "SVG Export Failed", ex.getMessage());
                }
            }));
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
                    reportStatus("Exported PNG to " + targetPath);
                } catch (IOException ex) {
                    MessageDialog.openError(getSite().getShell(), "PNG Export Failed", ex.getMessage());
                }
            }));
        }
    }

    private void reloadRendererFromDocument() {
        reloadRendererFromDocument(false);
    }

    /**
     * Reloads the canvas. With {@code keepViewport} the zoom, scroll and selection survive the reload. The
     * read-only state is pushed too, because an undo, redo or source apply can change it.
     */
    private void reloadRendererFromDocument(boolean keepViewport) {
        if (renderer == null || document == null) {
            return;
        }
        renderer.setReadOnly(document.isGraphicalReadOnly(), document.getGraphicalReadOnlyReason());
        try {
            renderer.loadXml(document.toXmlString(), keepViewport);
        } catch (IOException ex) {
            reportError("Error preparing XML for canvas: " + ex.getMessage());
        }
    }

    private void refreshSourceTextFromDocument() {
        // Unapplied source edits win over the document until they are applied or discarded.
        if (sourceView == null || sourceView.getControl().isDisposed() || sourceDirty) {
            return;
        }
        String xml;
        try {
            if (document != null) {
                xml = document.toXmlString();
            } else if (recoverySourceText != null) {
                xml = recoverySourceText;
            } else {
                return;
            }
        } catch (IOException ignored) {
            return; // keep last source text
        }
        try {
            syncingSourceText = true;
            sourceView.setText(xml);
        } finally {
            syncingSourceText = false;
        }
    }

    /** Applies pending XML Source edits before a save. Returns false, after showing the error, if they are invalid. */
    private boolean applyPendingSourceBeforeSave() {
        if (!sourceDirty) {
            return true;
        }
        String error = applySourceEdits();
        if (error != null) {
            MessageDialog.openError(getSite().getShell(), "Save Blocked",
                    "The XML Source has an error, so nothing was saved: " + error);
            return false;
        }
        return true;
    }

    @Override
    public void doSave(IProgressMonitor monitor) {
        if (!applyPendingSourceBeforeSave()) {
            return;
        }
        if (document == null) {
            MessageDialog.openError(getSite().getShell(), "Save Blocked",
                    "The file does not parse yet, so it cannot be saved. Fix the XML on the XML Source page first.");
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
                lastDiskBytes = bytes;
                document.markSaved(bytes);
                recordSavePoint();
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
                if (!applyPendingSourceBeforeSave()) {
                    return;
                }
                if (document == null) {
                    MessageDialog.openError(getSite().getShell(), "Save As Blocked",
                            "The file does not parse yet, so it cannot be saved. Fix the XML on the XML Source page first.");
                    return;
                }
                try {
                    byte[] bytes = document.toBytes();
                    // Our own write must not be reported back as an external change by the resource listener.
                    savingInternally = true;
                    try {
                        if (newFile.exists()) {
                            newFile.setContents(new ByteArrayInputStream(bytes), true, true, null);
                        } else {
                            newFile.create(new ByteArrayInputStream(bytes), true, null);
                        }
                    } finally {
                        savingInternally = false;
                    }
                    lastDiskBytes = bytes;
                    setInput(new FileEditorInput(newFile));
                    setPartName(newFile.getName());
                    document.markSaved(bytes);
                    recordSavePoint();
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

    /** The document is clean when the history is at the save point and no XML Source text is waiting to be applied. */
    private void updateDirty() {
        setDirty(sourceDirty || recoveredUnsaved || commandStack.getUndoTop() != savePointCommand);
    }

    private void recordSavePoint() {
        savePointCommand = commandStack.getUndoTop();
        recoveredUnsaved = false;
        setDirty(false);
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
            if (renderer != null) {
                renderer.selectElement(elementId);
            }
            refreshPropertiesPanel(elementId);
        }
    }

    @Override
    public <T> T getAdapter(Class<T> adapter) {
        if (IContentOutlinePage.class.equals(adapter)) {
            if (document == null) {
                return null; // recovery mode: nothing to outline until the file parses
            }
            if (outlinePage == null) {
                outlinePage = new BpmnOutlinePage(document, id -> {
                    if (renderer != null) {
                        renderer.selectElement(id);
                    }
                    refreshPropertiesPanel(id);
                });
            }
            return adapter.cast(outlinePage);
        }
        return super.getAdapter(adapter);
    }

    /**
     * Keeps the active runtime's declarative resources (.wid work item definitions) in step with the workspace: a
     * deleted or moved-away file is forgotten, and a new or changed file is read again. Reading runs in a job, and
     * the properties panel (which lists custom tasks) is refreshed on the UI thread afterwards.
     */
    private void syncDeclarativeResources(IResourceChangeEvent event) {
        ITargetRuntime runtime = activeRuntime;
        IResourceDelta root = event.getDelta();
        if (runtime == null || root == null) {
            return;
        }
        List<String> removed = new ArrayList<>();
        List<IFile> updated = new ArrayList<>();
        try {
            root.accept(delta -> {
                IResource res = delta.getResource();
                if (res.getType() != IResource.FILE || !"wid".equalsIgnoreCase(res.getFileExtension())) {
                    return true;
                }
                if (delta.getKind() == IResourceDelta.REMOVED) {
                    removed.add(res.getFullPath().toString());
                } else if (delta.getKind() == IResourceDelta.ADDED
                        || (delta.getFlags() & IResourceDelta.CONTENT) != 0) {
                    updated.add((IFile) res);
                }
                return true;
            });
        } catch (CoreException ignored) {
            return;
        }
        if (removed.isEmpty() && updated.isEmpty()) {
            return;
        }
        Job job = Job.create("Updating BPMN runtime resources", monitor -> {
            for (String path : removed) {
                runtime.forgetProjectResource(path);
            }
            for (IFile file : updated) {
                // The same key as the project scan, so a re-read replaces the file's earlier tasks.
                String path = file.getFullPath().toString();
                String content;
                try (InputStream in = file.getContents()) {
                    content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                } catch (Exception ex) {
                    runtime.forgetProjectResource(path); // unreadable or gone: it must leave no tasks behind
                    continue;
                }
                try {
                    runtime.onProjectResource(path, content);
                } catch (RuntimeException ex) {
                    runtime.forgetProjectResource(path); // a malformed descriptor contributes nothing
                }
            }
            Display.getDefault().asyncExec(() -> {
                refreshPropertiesPanel(selectedElementId);
                pushPaletteEntries();
            });
        });
        job.setSystem(true);
        job.schedule();
    }

    @Override
    public void resourceChanged(IResourceChangeEvent event) {
        syncDeclarativeResources(event);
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
                byte[] diskBytes;
                try (InputStream in = file.getContents(true)) {
                    diskBytes = in.readAllBytes();
                } catch (Exception ex) {
                    return;
                }
                if (Arrays.equals(diskBytes, lastDiskBytes)) {
                    return; // a refresh or touch that changed nothing
                }
                // Like Eclipse text editors: follow the disk silently when there are no unsaved edits, and ask
                // otherwise, so unsaved work is never overwritten silently (FR-01).
                boolean reload = !isDirty() || MessageDialog.openQuestion(
                        getSite().getShell(),
                        "File Changed Externally",
                        "'" + file.getName() + "' has been modified outside BPMN Studio and you have unsaved "
                                + "changes. Discard them and reload from disk?");
                if (reload) {
                    lastDiskBytes = diskBytes;
                    savePointCommand = null;
                    sourceDirty = false; // discarding the edits is the point of a reload; the source view follows disk
                    recoveredUnsaved = false;
                    commandStack.clear();
                    setDirty(false);
                    // A file that no longer parses goes to recovery mode instead of failing the reload.
                    try {
                        this.document = BpmnDocument.load(diskBytes);
                        this.loadProblem = null;
                        this.recoverySourceText = null;
                    } catch (Exception ex) {
                        enterRecovery(diskBytes, ex);
                    }
                    resolveTargetRuntime();
                    showDiagramOrRecovery();
                    setSourceEditable(loadProblem == null || loadProblem.repairable());
                    reloadRendererFromDocument();
                    refreshSourceTextFromDocument();
                    runValidation();
                    refreshDiagramCoverage();
                    pushPaletteEntries();
                    refreshPropertiesPanel(selectedElementId);
                } else {
                    lastDiskBytes = diskBytes; // the user kept their edits; do not ask again for this content
                }
            }
        });
    }

    @Override
    public void dispose() {
        // Each step runs even if an earlier one throws (for example a widget already disposed on Eclipse shutdown),
        // so the editor always reaches super.dispose() and releases its resources.
        if (javaCheckJob != null) {
            javaCheckJob.cancel();
        }
        runDisposeStep(() -> ResourcesPlugin.getWorkspace().removeResourceChangeListener(this));
        if (partPage != null && partListener != null) {
            runDisposeStep(() -> partPage.removePartListener(partListener));
        }
        if (sourceView != null) {
            runDisposeStep(sourceView::dispose);
        }
        IPreferenceStore preferences = preferenceStore();
        if (gridPreferenceListener != null && preferences != null) {
            runDisposeStep(() -> preferences.removePropertyChangeListener(gridPreferenceListener));
        }
        if (renderer != null) {
            runDisposeStep(renderer::dispose);
        }
        try {
            super.dispose();
        } finally {
            if (propertiesPanel != null) {
                runDisposeStep(propertiesPanel::dispose);
            }
            runDisposeStep(images::dispose);
        }
    }

    private static void runDisposeStep(Runnable step) {
        try {
            step.run();
        } catch (RuntimeException ex) {
            BpmnUiActivator plugin = BpmnUiActivator.getDefault();
            if (plugin != null) {
                plugin.getLog().log(new Status(IStatus.ERROR, BpmnUiActivator.PLUGIN_ID, "BPMN editor cleanup step failed", ex));
            }
        }
    }
}
