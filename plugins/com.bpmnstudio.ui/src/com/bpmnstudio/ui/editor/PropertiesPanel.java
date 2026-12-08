package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.ResourceManager;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ControlAdapter;
import org.eclipse.swt.events.ControlEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.forms.events.ExpansionAdapter;
import org.eclipse.ui.forms.events.ExpansionEvent;
import org.eclipse.ui.forms.events.HyperlinkAdapter;
import org.eclipse.ui.forms.events.HyperlinkEvent;
import org.eclipse.ui.forms.widgets.ExpandableComposite;
import org.eclipse.ui.forms.widgets.Form;
import org.eclipse.ui.forms.widgets.FormToolkit;
import org.eclipse.ui.forms.widgets.Hyperlink;
import org.eclipse.ui.forms.widgets.ScrolledForm;
import org.eclipse.ui.forms.widgets.Section;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.command.SetDocumentationCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.ColumnKind;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.properties.ReferenceKind;
import com.bpmnstudio.core.xml.BpmnNamespaces;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.ui.BpmnImages;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.java.JavaTypeSupport;
import com.bpmnstudio.ui.java.JavaTypeSupports;

/**
 * Element properties panel built on Eclipse Forms (UX-GUIDELINES sections 2 and 3).
 *
 * <p>The panel shows a form header (element icon, name, and a muted type and id line), then one collapsible
 * {@link Section} per group: General, each core {@link PropertySection}, the runtime's descriptors and the
 * custom task actions. Section expansion state is remembered per section id in the plug-in preference store.
 *
 * <p>Updates are in place when the structure is unchanged: {@link #show} computes a signature of the sections
 * and their field kinds, labels and options. A matching signature only swaps the field models behind the
 * existing controls and re-reads their values, skipping the control that has focus. Any other change
 * rebuilds the content inside {@code setRedraw(false)}, keeping the scroll origin for the same element.
 *
 * <p>Single-line text commits on focus-out or Enter, multi-line text on focus-out or Ctrl+Enter, and Esc
 * restores the model value. A commit only reaches the editor when the text differs from the model.
 */
final class PropertiesPanel {

    /** Callbacks into the editor, which owns the document, the command stack and the canvas. */
    interface Host {
        /** Executes a property command. A null command is a no-op. */
        void apply(ICommand command);

        /** Renames an element id. Returns false when the rename was rejected (the editor reports why). */
        boolean renameElement(String oldId, String newId);

        /** Asks for the name of a new root element; null when cancelled. */
        String askNewName(ReferenceKind kind);

        /** Lets the user pick a process from the workspace; null when cancelled. */
        String pickProcess();

        /** Starts the canvas tool that creates a custom task of the given kind. */
        void addCustomTask(CustomTaskDescriptor task);

        /** The project of the edited file, which scopes Java class browsing; null when not a workspace file. */
        IProject project();
    }

    private static final String GENERAL = "general";
    private static final String RUNTIME = "runtime";
    private static final String CUSTOM_TASKS = "customTasks";
    private static final String LOOP = "loop";
    private static final String EXPANDED_KEY = "properties.section.expanded.";
    private static final List<String> GENERAL_LABELS = List.of("Name", "ID", "Documentation");
    private static final String TOP_LEVEL_TITLE = "Properties";
    private static final String REMOVE = "Remove";
    /** Widget data key: the value the control last showed or committed (see {@link #syncText}). */
    private static final String SHOWN = "bpmn.shown";
    /** Global definition sections: titled with their item count and collapsed while empty. */
    private static final Set<String> GLOBAL_SECTIONS = Set.of("messages", "signals", "errors", "escalations");
    /** Visible rows of a table field before it scrolls (the PDE Extensions page look). */
    private static final int TABLE_ROWS = 5;
    /** Table data key: the row to select after the next in-place refresh (set by row edits). */
    private static final String NEXT_SELECTION = "bpmn.nextSelection";
    /** Table data key: the cell texts the table currently shows, so unchanged rows are not rebuilt. */
    private static final String ROWS_SHOWN = "bpmn.rowsShown";

    private final Host host;
    private final JavaTypeSupport javaTypes = JavaTypeSupports.create();
    private final ResourceManager images;
    private final FormToolkit toolkit;
    private final ScrolledForm scrolled;
    private final Form form;
    private final Composite body;
    private Label secondaryLabel;

    private BpmnDocument document;
    private Model model;
    /** One entry per bound property field, in build order. Entries are replaced on in-place updates. */
    private final List<PropertyField> boundFields = new ArrayList<>();
    /** Re-reads the model into one control. Run after every in-place update. */
    private final List<Runnable> syncers = new ArrayList<>();
    /** Title of the section whose fields are being bound, or {@code null}. */
    private String currentSectionTitle;

    PropertiesPanel(Composite parent, ResourceManager images, Host host) {
        this.host = host;
        this.images = images;
        this.toolkit = new FormToolkit(parent.getDisplay());
        this.scrolled = toolkit.createScrolledForm(parent);
        this.scrolled.setExpandHorizontal(true);
        this.scrolled.setExpandVertical(true);
        this.scrolled.addControlListener(new ControlAdapter() {
            @Override
            public void controlResized(ControlEvent e) {
                scrolled.reflow(true);
            }
        });
        this.form = scrolled.getForm();
        this.body = form.getBody();
        body.setLayout(new GridLayout(1, false));
        form.setText(TOP_LEVEL_TITLE);
    }

    boolean isDisposed() {
        return scrolled.isDisposed();
    }

    /** Releases the form toolkit. Widgets go away with the editor's composites; images belong to the caller. */
    void dispose() {
        toolkit.dispose();
    }

    /**
     * Shows the properties of the element with the given id. A null id selects the first process, or the
     * definitions element when there is none (the same rule as {@link BpmnPropertySections#forElement}).
     */
    void show(BpmnDocument doc, ITargetRuntime runtime, String elementId) {
        this.document = doc;
        Model next = Model.of(doc, runtime, elementId);
        if (next == null) {
            showEmpty();
            model = null;
            return;
        }
        if (model != null && next.signature().equals(model.signature())) {
            updateInPlace(next);
        } else {
            rebuild(next, model != null && Objects.equals(model.elementId(), next.elementId()));
        }
        model = next;
    }

    // ================================================================ model

    /** Everything the panel shows for one selection, computed from the live document. */
    private record Model(String elementId, String targetId, String localName, String title, String secondary,
                         boolean editable, String readOnlyReason, String runtimeName,
                         List<PropertySection> sections, List<PropertyDescriptor> descriptors,
                         List<CustomTaskDescriptor> customTasks, List<PropertyField> fields, List<String> labels,
                         String signature, Element target) {

        static Model of(BpmnDocument doc, ITargetRuntime runtime, String elementId) {
            Element target = elementId != null ? doc.findElementById(elementId) : defaultTarget(doc);
            if (target == null) {
                return null;
            }
            String targetId = target.getAttribute("id");
            String localName = localNameOf(target);
            String name = target.getAttribute("name");
            String typeText = humanTypeName(target);
            String title = !name.isBlank() ? name : (!targetId.isBlank() ? targetId : typeText);
            String secondary = targetId.isBlank() ? typeText : typeText + " · " + targetId;
            boolean editable = !doc.isGraphicalReadOnly();

            List<PropertySection> sections = new ArrayList<>(BpmnPropertySections.forElement(doc, elementId));
            if (!targetId.isBlank()) {
                sections.addAll(engineSections(doc, runtime, targetId));
            }
            Set<String> coreAttributes = BpmnPropertySections.editedAttributes(localName);
            List<PropertyDescriptor> descriptors = runtime.getPropertyDescriptors(localName).stream()
                    .filter(pd -> pd.appliesTo(localName) && !"name".equals(pd.localAttributeName()))
                    .filter(pd -> !isPlainAttribute(pd) || !coreAttributes.contains(pd.localAttributeName()))
                    .toList();
            List<CustomTaskDescriptor> customTasks = runtime.getCustomTasks();
            List<PropertyField> fields = new ArrayList<>();
            List<String> labels = new ArrayList<>(GENERAL_LABELS);
            for (PropertySection section : sections) {
                for (PropertyField field : section.fields()) {
                    fields.add(field);
                    if (!(field instanceof PropertyField.BooleanField) && !(field instanceof PropertyField.ActionField)
                            && !(field instanceof PropertyField.TableField)) {
                        labels.add(field.label());
                    }
                }
            }
            descriptors.forEach(pd -> labels.add(pd.label()));

            String signature = signatureOf(elementId, targetId, localName, runtime.getId(), editable,
                    sections, descriptors, customTasks);
            return new Model(elementId, targetId, localName, title, secondary, editable,
                    doc.getGraphicalReadOnlyReason(), runtime.getName(), sections, descriptors, customTasks,
                    fields, labels, signature, target);
        }

        private static Element defaultTarget(BpmnDocument doc) {
            return doc.getProcesses().isEmpty() ? doc.getDefinitionsElement() : doc.getProcesses().get(0);
        }
    }

    /**
     * Engine sections for the element. A faulty runtime is logged and contributes no sections, so it cannot break
     * the panel.
     */
    private static List<PropertySection> engineSections(BpmnDocument doc, ITargetRuntime runtime, String targetId) {
        try {
            List<PropertySection> sections = runtime.getPropertySections(doc, targetId);
            return sections == null ? List.of() : sections;
        } catch (RuntimeException e) {
            logError("Runtime " + runtime.getId() + " failed to provide property sections for " + targetId, e);
            return List.of();
        }
    }

    private static void logError(String message, Throwable t) {
        BpmnUiActivator plugin = BpmnUiActivator.getDefault();
        if (plugin != null) {
            plugin.getLog().log(new Status(IStatus.ERROR, BpmnUiActivator.PLUGIN_ID, message, t));
        }
    }

    /** A descriptor for an attribute without a namespace, i.e. one the core sections may already edit. */
    private static boolean isPlainAttribute(PropertyDescriptor pd) {
        return pd.namespaceUri() == null || pd.namespaceUri().isBlank();
    }

    private static String signatureOf(String elementId, String targetId, String localName, String runtimeId,
                                      boolean editable, List<PropertySection> sections,
                                      List<PropertyDescriptor> descriptors, List<CustomTaskDescriptor> customTasks) {
        StringBuilder sb = new StringBuilder();
        sb.append(elementId).append('|').append(targetId).append('|').append(localName).append('|')
                .append(runtimeId).append('|').append(editable).append('|');
        for (PropertySection section : sections) {
            sb.append(section.id()).append('|').append(section.title()).append('{');
            for (PropertyField field : section.fields()) {
                sb.append(fieldSignature(field)).append(';');
            }
            sb.append('}');
        }
        sb.append('#');
        for (PropertyDescriptor pd : descriptors) {
            sb.append(pd.id()).append('|').append(pd.label()).append('|').append(pd.fieldType()).append('|')
                    .append(pd.namespaceUri()).append('|').append(pd.localAttributeName()).append('|')
                    .append(pd.allowedValues()).append(';');
        }
        sb.append('#');
        for (CustomTaskDescriptor ct : customTasks) {
            sb.append(ct.name()).append(';');
        }
        return sb.toString();
    }

    private static String fieldSignature(PropertyField field) {
        return switch (field) {
            case PropertyField.TextField f -> "T:" + f.label() + '|' + f.tooltip() + '|' + f.multiline();
            case PropertyField.BooleanField f -> "B:" + f.label() + '|' + f.tooltip();
            case PropertyField.ChoiceField f -> "C:" + f.label() + '|' + f.tooltip() + '|' + f.choices();
            case PropertyField.ReferenceField f -> "R:" + f.label() + '|' + f.tooltip() + '|' + f.kind() + '|'
                    + (f.createNewNamed() != null) + '|' + referenceEntries(f);
            case PropertyField.ActionField f -> "A:" + f.label() + '|' + f.tooltip() + '|' + f.enabled();
            case PropertyField.ClassField f -> "J:" + f.label() + '|' + f.tooltip() + '|' + f.supertypes();
            case PropertyField.TableField f -> "L:" + f.label() + '|' + f.tooltip() + '|' + f.columns() + '|'
                    + f.nested();
        };
    }

    // ================================================================ building

    private void showEmpty() {
        form.setText(TOP_LEVEL_TITLE);
        form.setImage(null);
        form.setMessage(null);
        scrolled.setRedraw(false);
        try {
            for (Control c : body.getChildren()) {
                c.dispose();
            }
            secondaryLabel = null;
            boundFields.clear();
            syncers.clear();
            Label hint = toolkit.createLabel(body, "Select an element on the canvas to edit its properties.",
                    SWT.WRAP);
            hint.setLayoutData(fillWidth(SWT.TOP));
            scrolled.reflow(true);
        } finally {
            scrolled.setRedraw(true);
        }
    }

    private void rebuild(Model m, boolean sameElement) {
        scrolled.setRedraw(false);
        try {
            Point origin = sameElement ? scrolled.getOrigin() : new Point(0, 0);
            for (Control c : body.getChildren()) {
                c.dispose();
            }
            boundFields.clear();
            syncers.clear();
            int labelWidth = measureLabelWidth(m.labels());
            form.setImage(images.createImage(BpmnImages.elementType(m.localName())));
            applyHeader(m);

            secondaryLabel = toolkit.createLabel(body, m.secondary(), SWT.WRAP);
            secondaryLabel.setForeground(JFaceResources.getColorRegistry().get(JFacePreferences.QUALIFIER_COLOR));
            secondaryLabel.setLayoutData(fillWidth(SWT.CENTER));

            buildGeneralSection(m, labelWidth);
            for (PropertySection section : m.sections()) {
                Composite client = createSection(section.id(), sectionTitle(section), defaultExpanded(section));
                currentSectionTitle = section.title();
                for (PropertyField field : section.fields()) {
                    bindField(client, field, m, labelWidth);
                }
                currentSectionTitle = null;
            }
            if (!m.descriptors().isEmpty()) {
                Composite client = createSection(RUNTIME, m.runtimeName(), true);
                for (PropertyDescriptor pd : m.descriptors()) {
                    bindDescriptor(client, pd, m, labelWidth);
                }
            }
            if (m.editable() && !m.customTasks().isEmpty()) {
                Composite client = createSection(CUSTOM_TASKS, "Custom Tasks", true);
                for (CustomTaskDescriptor ct : m.customTasks()) {
                    Hyperlink link = toolkit.createHyperlink(client, "Add " + ct.name(), SWT.WRAP);
                    link.setToolTipText(ct.description());
                    link.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, true, false, 2, 1));
                    link.addHyperlinkListener(new HyperlinkAdapter() {
                        @Override
                        public void linkActivated(HyperlinkEvent e) {
                            host.addCustomTask(ct);
                        }
                    });
                }
            }
            scrolled.reflow(true);
            scrolled.setOrigin(origin);
        } finally {
            scrolled.setRedraw(true);
        }
    }

    /** Structure unchanged: swap the field models behind the existing controls and re-read their values. */
    private void updateInPlace(Model m) {
        for (int i = 0; i < boundFields.size(); i++) {
            boundFields.set(i, m.fields().get(i));
        }
        applyHeader(m);
        secondaryLabel.setText(m.secondary());
        for (Runnable sync : syncers) {
            sync.run();
        }
    }

    private void applyHeader(Model m) {
        form.setText(m.title());
        if (m.editable()) {
            form.setMessage(null);
        } else {
            String reason = m.readOnlyReason() == null ? "" : m.readOnlyReason();
            form.setMessage("Read-only: " + reason, IMessageProvider.WARNING);
        }
    }

    /** One width for every label in the panel, measured once per build (UX-GUIDELINES section 2). */
    private int measureLabelWidth(List<String> labels) {
        GC gc = new GC(body);
        try {
            int width = 0;
            for (String text : labels) {
                width = Math.max(width, gc.textExtent(text).x);
            }
            return width;
        } finally {
            gc.dispose();
        }
    }

    /** Creates a Forms section with a remembered expansion state and returns its two-column client. */
    private Composite createSection(String id, String title, boolean defaultExpanded) {
        boolean expanded = isExpanded(id, defaultExpanded);
        int style = ExpandableComposite.TWISTIE | Section.TITLE_BAR | (expanded ? ExpandableComposite.EXPANDED : 0);
        Section section = toolkit.createSection(body, style);
        section.setText(title);
        section.setLayoutData(fillWidth(SWT.TOP));
        section.addExpansionListener(new ExpansionAdapter() {
            @Override
            public void expansionStateChanged(ExpansionEvent e) {
                rememberExpanded(id, e.getState());
                scrolled.reflow(true);
            }
        });
        Composite client = toolkit.createComposite(section);
        client.setLayout(new GridLayout(2, false));
        section.setClient(client);
        return client;
    }

    /**
     * Fills the available width without the content's preferred width, so long text (Documentation, scripts)
     * cannot widen the panel beyond its sash pane. Multi-line text wraps within that width.
     */
    private static GridData fillWidth(int verticalAlign) {
        GridData gd = new GridData(SWT.FILL, verticalAlign, true, false);
        gd.widthHint = 0;
        return gd;
    }

    private static IPreferenceStore preferences() {
        return BpmnUiActivator.getDefault() == null ? null : BpmnUiActivator.getDefault().getPreferenceStore();
    }

    /** Remembered state once the user has toggled the section, otherwise the default for this section. */
    private static boolean isExpanded(String sectionId, boolean defaultExpanded) {
        IPreferenceStore store = preferences();
        String key = EXPANDED_KEY + sectionId;
        if (store != null && store.contains(key)) {
            return store.getBoolean(key);
        }
        return defaultExpanded;
    }

    /** Loop starts collapsed (rarely used, UX-GUIDELINES section 2); empty global sections start collapsed. */
    private static boolean defaultExpanded(PropertySection section) {
        if (GLOBAL_SECTIONS.contains(section.id())) {
            return itemCount(section) > 0;
        }
        return !LOOP.equals(section.id());
    }

    /** Global sections show their item count in the title, e.g. "Messages (2)". */
    private static String sectionTitle(PropertySection section) {
        return GLOBAL_SECTIONS.contains(section.id())
                ? section.title() + " (" + itemCount(section) + ")"
                : section.title();
    }

    /** One "Remove" action per item in the global definition sections. */
    private static int itemCount(PropertySection section) {
        return (int) section.fields().stream()
                .filter(f -> f instanceof PropertyField.ActionField a && REMOVE.equals(a.label()))
                .count();
    }

    private static void rememberExpanded(String sectionId, boolean expanded) {
        IPreferenceStore store = preferences();
        if (store != null) {
            store.setValue(EXPANDED_KEY + sectionId, expanded);
        }
    }

    private void buildGeneralSection(Model m, int labelWidth) {
        Composite client = createSection(GENERAL, "General", true);
        String targetId = m.targetId();
        boolean hasId = !targetId.isBlank();

        textField(client, labelWidth, "Name", null, false, false, m.editable(),
                () -> attribute(targetId, "name"),
                value -> {
                    if (hasId) {
                        host.apply(new SetAttributeCommand(document, targetId, "name", value));
                    }
                    return true;
                });
        textField(client, labelWidth, "ID", "Element id. Renaming updates references in the file.",
                false, true, m.editable(), () -> targetId,
                value -> {
                    String newId = value.trim();
                    return hasId && !newId.isBlank() && !newId.equals(targetId)
                            && host.renameElement(targetId, newId);
                });
        textField(client, labelWidth, "Documentation", null, true, false, m.editable(),
                () -> readChildText(document.findElementById(targetId), "documentation"),
                value -> {
                    if (hasId) {
                        host.apply(new SetDocumentationCommand(document, targetId, value));
                    }
                    return true;
                });
    }

    private void bindField(Composite parent, PropertyField field, Model m, int labelWidth) {
        int index = boundFields.size();
        boundFields.add(field);
        boolean editable = m.editable();
        if (field instanceof PropertyField.TextField f) {
            bindTextField(parent, index, f, labelWidth, editable);
        } else if (field instanceof PropertyField.BooleanField f) {
            bindBooleanField(parent, index, f, editable);
        } else if (field instanceof PropertyField.ChoiceField f) {
            bindChoiceField(parent, index, f, labelWidth, editable);
        } else if (field instanceof PropertyField.ReferenceField f) {
            bindReferenceField(parent, index, f, labelWidth, editable);
        } else if (field instanceof PropertyField.ActionField f) {
            bindActionField(parent, index, f, editable);
        } else if (field instanceof PropertyField.ClassField f) {
            bindClassField(parent, index, f, labelWidth, m.targetId(), editable);
        } else if (field instanceof PropertyField.TableField f) {
            bindTableField(parent, index, f, m.targetId(), editable);
        }
    }

    private void bindTextField(Composite parent, int index, PropertyField.TextField f, int labelWidth,
                               boolean editable) {
        textField(parent, labelWidth, f.label(), f.tooltip(), f.multiline(), f.multiline(), editable,
                () -> nz(fieldAt(index, PropertyField.TextField.class).value().get()),
                value -> {
                    host.apply(fieldAt(index, PropertyField.TextField.class).setter().apply(value));
                    return true;
                });
    }

    private void bindBooleanField(Composite parent, int index, PropertyField.BooleanField f, boolean editable) {
        Button check = toolkit.createButton(parent, f.label(), SWT.CHECK);
        check.setToolTipText(f.tooltip());
        check.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
        check.setEnabled(editable);
        check.setSelection(Boolean.TRUE.equals(f.value().get()));
        check.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                host.apply(fieldAt(index, PropertyField.BooleanField.class).setter().apply(check.getSelection()));
            }
        });
        syncers.add(() -> check.setSelection(
                Boolean.TRUE.equals(fieldAt(index, PropertyField.BooleanField.class).value().get())));
    }

    private void bindChoiceField(Composite parent, int index, PropertyField.ChoiceField f, int labelWidth,
                                 boolean editable) {
        addLabel(parent, f.label(), f.tooltip(), labelWidth, SWT.CENTER);
        Combo combo = combo(parent, SWT.DROP_DOWN | SWT.READ_ONLY);
        combo.setLayoutData(fillWidth(SWT.CENTER));
        combo.setToolTipText(f.tooltip());
        combo.setEnabled(editable);
        List<Choice> choices = f.choices();
        for (Choice choice : choices) {
            combo.add(choice.label());
        }
        syncCombo(combo, () -> choiceIndex(fieldAt(index, PropertyField.ChoiceField.class)));
        combo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                int idx = combo.getSelectionIndex();
                if (idx >= 0) {
                    markShown(combo, combo.getText());
                    PropertyField.ChoiceField current = fieldAt(index, PropertyField.ChoiceField.class);
                    host.apply(current.setter().apply(current.choices().get(idx).value()));
                }
            }
        });
    }

    private static int choiceIndex(PropertyField.ChoiceField f) {
        String current = nz(f.value().get());
        for (int i = 0; i < f.choices().size(); i++) {
            if (f.choices().get(i).value().equals(current)) {
                return i;
            }
        }
        return -1;
    }

    private void bindReferenceField(Composite parent, int index, PropertyField.ReferenceField f, int labelWidth,
                                    boolean editable) {
        boolean isProcess = f.kind() == ReferenceKind.PROCESS;
        boolean canCreate = f.createNewNamed() != null;
        addLabel(parent, f.label(), f.tooltip(), labelWidth, SWT.CENTER);
        Composite row = toolkit.createComposite(parent);
        GridLayout rowLayout = new GridLayout(1 + (isProcess ? 1 : 0) + (canCreate ? 1 : 0), false);
        rowLayout.marginWidth = 0;
        rowLayout.marginHeight = 0;
        row.setLayout(rowLayout);
        row.setLayoutData(fillWidth(SWT.CENTER));

        // Process references may name a process in another file, so the combo accepts typed ids.
        Combo combo = combo(row, isProcess ? SWT.DROP_DOWN : (SWT.DROP_DOWN | SWT.READ_ONLY));
        combo.setLayoutData(fillWidth(SWT.CENTER));
        combo.setToolTipText(f.tooltip());
        combo.setEnabled(editable);
        for (RefEntry entry : referenceEntries(f)) {
            combo.add(entry.label());
        }
        syncCombo(combo, () -> referenceIndex(fieldAt(index, PropertyField.ReferenceField.class)));
        combo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                int idx = combo.getSelectionIndex();
                if (idx >= 0) {
                    markShown(combo, combo.getText());
                    applyReference(index, referenceEntries(fieldAt(index, PropertyField.ReferenceField.class))
                            .get(idx).value());
                }
            }
        });
        if (isProcess) {
            Listener commitTyped = ev -> {
                if (combo.isDisposed()) {
                    return;
                }
                String typed = combo.getText().trim();
                List<RefEntry> entries = referenceEntries(fieldAt(index, PropertyField.ReferenceField.class));
                String value = entries.stream().filter(en -> en.label().equals(typed)).findFirst()
                        .map(RefEntry::value).orElse(typed);
                markShown(combo, combo.getText());
                applyReference(index, value);
            };
            combo.addListener(SWT.FocusOut, commitTyped);
            combo.addListener(SWT.DefaultSelection, commitTyped);
        }
        if (canCreate) {
            Button newBtn = toolkit.createButton(row, "New…", SWT.PUSH);
            newBtn.setToolTipText("Create a new " + f.kind().elementName() + " and reference it.");
            newBtn.setEnabled(editable);
            newBtn.addSelectionListener(new SelectionAdapter() {
                @Override
                public void widgetSelected(SelectionEvent e) {
                    String name = host.askNewName(f.kind());
                    if (name != null) {
                        host.apply(fieldAt(index, PropertyField.ReferenceField.class).createNewNamed().apply(name));
                    }
                }
            });
        }
        if (isProcess) {
            Button browseBtn = toolkit.createButton(row, "Browse…", SWT.PUSH);
            browseBtn.setToolTipText("Pick a process from the BPMN files in the workspace.");
            browseBtn.setEnabled(editable);
            browseBtn.addSelectionListener(new SelectionAdapter() {
                @Override
                public void widgetSelected(SelectionEvent e) {
                    String picked = host.pickProcess();
                    if (picked != null) {
                        applyReference(index, picked);
                    }
                }
            });
        }
    }

    private void applyReference(int index, String value) {
        PropertyField.ReferenceField current = fieldAt(index, PropertyField.ReferenceField.class);
        host.apply(current.setter().apply(value.isEmpty() ? null : value));
    }

    private static int referenceIndex(PropertyField.ReferenceField f) {
        String current = nz(f.currentId().get());
        List<RefEntry> entries = referenceEntries(f);
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).value().equals(current)) {
                return i;
            }
        }
        return 0;
    }

    private void bindActionField(Composite parent, int index, PropertyField.ActionField f, boolean editable) {
        Button btn = toolkit.createButton(parent, f.label(), SWT.PUSH);
        btn.setToolTipText(f.tooltip());
        btn.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false, 2, 1));
        btn.setEnabled(f.enabled() && editable);
        btn.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                host.apply(fieldAt(index, PropertyField.ActionField.class).action().get());
            }
        });
    }

    private void bindDescriptor(Composite parent, PropertyDescriptor pd, Model m, int labelWidth) {
        String targetId = m.targetId();
        boolean editable = m.editable();
        Supplier<String> current = () -> {
            Element el = document.findElementById(targetId);
            if (el == null) {
                return "";
            }
            String v = (pd.namespaceUri() != null && !pd.namespaceUri().isBlank())
                    ? el.getAttributeNS(pd.namespaceUri(), pd.localAttributeName())
                    : el.getAttribute(pd.localAttributeName());
            return nz(v);
        };
        Predicate<String> write = value -> {
            if (!targetId.isBlank()) {
                host.apply(new SetAttributeCommand(document, targetId, pd.namespaceUri(),
                        pd.qualifiedAttributeName(), pd.localAttributeName(), value.isBlank() ? null : value));
            }
            return true;
        };

        if (pd.fieldType() == PropertyDescriptor.FieldType.BOOLEAN) {
            addLabel(parent, pd.label(), pd.description(), labelWidth, SWT.CENTER);
            Button check = toolkit.createButton(parent, "", SWT.CHECK);
            check.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, true, false));
            check.setEnabled(editable);
            check.setSelection("true".equalsIgnoreCase(current.get()));
            check.addSelectionListener(new SelectionAdapter() {
                @Override
                public void widgetSelected(SelectionEvent e) {
                    write.test(String.valueOf(check.getSelection()));
                }
            });
            syncers.add(() -> check.setSelection("true".equalsIgnoreCase(current.get())));
        } else if (pd.fieldType() == PropertyDescriptor.FieldType.ENUM && !pd.allowedValues().isEmpty()) {
            addLabel(parent, pd.label(), pd.description(), labelWidth, SWT.CENTER);
            Combo combo = combo(parent, SWT.DROP_DOWN | SWT.READ_ONLY);
            combo.setLayoutData(fillWidth(SWT.CENTER));
            combo.setToolTipText(pd.description());
            combo.setEnabled(editable);
            combo.add("");
            pd.allowedValues().forEach(combo::add);
            syncCombo(combo, () -> pd.allowedValues().indexOf(current.get()) + 1);
            combo.addSelectionListener(new SelectionAdapter() {
                @Override
                public void widgetSelected(SelectionEvent e) {
                    int idx = combo.getSelectionIndex();
                    markShown(combo, combo.getText());
                    write.test(idx <= 0 ? "" : pd.allowedValues().get(idx - 1));
                }
            });
        } else {
            boolean monospace = pd.fieldType() == PropertyDescriptor.FieldType.EXPRESSION
                    || pd.fieldType() == PropertyDescriptor.FieldType.JAVA_TYPE;
            textField(parent, labelWidth, pd.label(), pd.description(), false, monospace, editable, current,
                    write);
        }
    }

    /**
     * Class name: the label is a hyperlink (opens the class, or creates it when it does not resolve), then a monospace
     * text with Browse. Commits like a text field.
     */
    private void bindClassField(Composite parent, int index, PropertyField.ClassField f, int labelWidth,
                                String targetId, boolean editable) {
        Hyperlink link = toolkit.createHyperlink(parent, f.label(), SWT.NONE);
        link.setToolTipText(f.tooltip());
        GridData linkData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
        linkData.widthHint = labelWidth;
        link.setLayoutData(linkData);
        link.addHyperlinkListener(new HyperlinkAdapter() {
            @Override
            public void linkActivated(HyperlinkEvent e) {
                openOrCreateClass(index, targetId, editable);
            }
        });

        Composite row = toolkit.createComposite(parent);
        GridLayout rowLayout = new GridLayout(2, false);
        rowLayout.marginWidth = 0;
        rowLayout.marginHeight = 0;
        row.setLayout(rowLayout);
        row.setLayoutData(fillWidth(SWT.CENTER));
        textValue(row, f.tooltip(), false, true, editable,
                () -> nz(fieldAt(index, PropertyField.ClassField.class).value().get()),
                value -> {
                    host.apply(fieldAt(index, PropertyField.ClassField.class).setter().apply(value.trim()));
                    return true;
                });

        ClassTypeActions actions = actionsFor();
        Button browse = toolkit.createButton(row, "Browse...", SWT.PUSH);
        browse.setToolTipText(actions.browseTooltip());
        browse.setEnabled(editable && actions.canBrowse());
        browse.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                PropertyField.ClassField current = fieldAt(index, PropertyField.ClassField.class);
                String fqn = actions.browse(body.getShell(), current.supertypes(), nz(current.value().get()));
                if (fqn != null) {
                    host.apply(current.setter().apply(fqn));
                }
            }
        });
    }

    /** Opens a resolving class in the Java editor; otherwise creates it (editable files in a Java project). */
    private void openOrCreateClass(int index, String targetId, boolean editable) {
        PropertyField.ClassField field = fieldAt(index, PropertyField.ClassField.class);
        ClassTypeActions actions = actionsFor();
        Shell shell = body.getShell();
        String value = nz(field.value().get()).trim();
        if (!value.isBlank() && javaTypes.exists(host.project(), value)) {
            actions.open(shell, value);
        } else if (!actions.canCreate()) {
            actions.explainUnavailable(shell);
        } else if (!editable) {
            MessageDialog.openInformation(shell, "Java Class",
                    (value.isBlank() ? "No class is set." : value + " was not found in the Java projects.")
                            + " This file is read-only, so no class can be created.");
        } else {
            String suggested = ClassTypeActions.suggestName(classNameBase(targetId), field.supertypes());
            String fqn = actions.create(shell, field.supertypes(), suggested, value);
            if (fqn != null) {
                host.apply(field.setter().apply(fqn));
            }
        }
    }

    /**
     * Table of rows (the PDE Extensions page look): a table with the listed columns and Add, Edit, Remove, Up and
     * Down on the right. Row edits build the complete new row list and hand it to the setter.
     */
    private void bindTableField(Composite parent, int index, PropertyField.TableField f, String targetId,
                                boolean editable) {
        // A table that is the only content of a section titled like the table needs no second heading.
        if (!f.label().equals(currentSectionTitle)) {
            Label label = toolkit.createLabel(parent, f.label());
            label.setToolTipText(f.tooltip());
            label.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
        }

        Composite area = toolkit.createComposite(parent);
        area.setToolTipText(f.tooltip());
        GridLayout areaLayout = new GridLayout(2, false);
        areaLayout.marginWidth = 0;
        areaLayout.marginHeight = 0;
        area.setLayout(areaLayout);
        area.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false, 2, 1));

        Composite tableHost = toolkit.createComposite(area);
        TableColumnLayout columnLayout = new TableColumnLayout();
        tableHost.setLayout(columnLayout);
        Table table = toolkit.createTable(tableHost, SWT.FULL_SELECTION | SWT.BORDER);
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        GridData tableData = new GridData(SWT.FILL, SWT.FILL, true, false);
        tableData.heightHint = table.getItemHeight() * TABLE_ROWS + table.getHeaderHeight() + 4;
        tableHost.setLayoutData(tableData);

        List<Column> listed = f.columns().stream().filter(Column::listed).toList();
        for (Column column : listed) {
            TableColumn tc = new TableColumn(table, SWT.NONE);
            tc.setText(column.header());
            // Class names and expressions are the long values: give them the room.
            int weight = column.kind() == ColumnKind.CLASS || column.kind() == ColumnKind.EXPRESSION ? 2 : 1;
            columnLayout.setColumnData(tc, new ColumnWeightData(weight, 40, true));
        }
        // Cells may be shortened (class names show their simple name): the tooltip gives the full value.
        table.addListener(SWT.MouseHover, e -> {
            String tip = null;
            TableItem item = table.getItem(new Point(e.x, e.y));
            if (item != null) {
                int rowIndex = table.indexOf(item);
                for (int c = 0; c < listed.size(); c++) {
                    if (item.getBounds(c).contains(e.x, e.y)) {
                        List<Row> rows = fieldAt(index, PropertyField.TableField.class).rows().get();
                        String full = rowIndex < rows.size() ? rows.get(rowIndex).get(listed.get(c).key()) : null;
                        tip = full == null || full.isBlank() || full.equals(item.getText(c)) ? null : full;
                        break;
                    }
                }
            }
            if (!java.util.Objects.equals(tip, table.getToolTipText())) {
                table.setToolTipText(tip);
            }
        });

        Composite bar = toolkit.createComposite(area);
        GridLayout barLayout = new GridLayout(1, false);
        barLayout.marginWidth = 0;
        barLayout.marginHeight = 0;
        bar.setLayout(barLayout);
        bar.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));
        RowButtons buttons = new RowButtons(barButton(bar, "Add..."), barButton(bar, "Edit..."),
                barButton(bar, "Remove"), barButton(bar, "Up"), barButton(bar, "Down"));

        Runnable reload = () -> reloadRows(table, index, listed, buttons, editable);
        buttons.add().addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                addRow(index, table, targetId);
            }
        });
        buttons.edit().addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                editRow(index, table, targetId);
            }
        });
        buttons.remove().addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                removeRow(index, table);
            }
        });
        buttons.up().addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                moveRow(index, table, -1);
            }
        });
        buttons.down().addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                moveRow(index, table, 1);
            }
        });
        table.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                updateRowButtons(table, buttons, editable);
            }
        });
        table.addListener(SWT.DefaultSelection, ev -> {
            if (editable) {
                editRow(index, table, targetId);
            }
        });
        table.addListener(SWT.KeyDown, ev -> {
            if (ev.keyCode == SWT.DEL && editable) {
                ev.doit = false;
                removeRow(index, table);
            }
        });
        syncers.add(reload);
        reload.run();
    }

    private Button barButton(Composite parent, String text) {
        Button button = toolkit.createButton(parent, text, SWT.PUSH);
        button.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        return button;
    }

    private record RowButtons(Button add, Button edit, Button remove, Button up, Button down) {
    }

    /** Re-reads the rows into the table, keeping the selection (or the row a recent edit asked to select). */
    private void reloadRows(Table table, int index, List<Column> listed, RowButtons buttons, boolean editable) {
        if (table.isDisposed()) {
            return;
        }
        List<Row> rows = fieldAt(index, PropertyField.TableField.class).rows().get();
        List<List<String>> texts = new ArrayList<>();
        for (Row row : rows) {
            List<String> line = new ArrayList<>();
            for (Column column : listed) {
                line.add(cellText(column, row));
            }
            texts.add(line);
        }
        Integer next = (Integer) table.getData(NEXT_SELECTION);
        table.setData(NEXT_SELECTION, null);
        int selected = next != null ? next : table.getSelectionIndex();
        if (!texts.equals(table.getData(ROWS_SHOWN))) {
            table.setRedraw(false);
            try {
                table.removeAll();
                for (List<String> line : texts) {
                    new TableItem(table, SWT.NONE).setText(line.toArray(String[]::new));
                }
            } finally {
                table.setRedraw(true);
            }
            table.setData(ROWS_SHOWN, texts);
        }
        if (selected >= table.getItemCount()) {
            selected = table.getItemCount() - 1;
        }
        if (selected >= 0) {
            table.setSelection(selected);
        } else {
            table.deselectAll();
        }
        updateRowButtons(table, buttons, editable);
    }

    private static void updateRowButtons(Table table, RowButtons buttons, boolean editable) {
        int sel = table.getSelectionIndex();
        int count = table.getItemCount();
        boolean has = sel >= 0;
        buttons.add().setEnabled(editable);
        buttons.edit().setEnabled(editable && has);
        buttons.remove().setEnabled(editable && has);
        buttons.up().setEnabled(editable && has && sel > 0);
        buttons.down().setEnabled(editable && has && sel < count - 1);
    }

    private void addRow(int index, Table table, String targetId) {
        RowEditDialog dialog = new RowEditDialog(body.getShell(), fieldAt(index, PropertyField.TableField.class).label(),
                fieldAt(index, PropertyField.TableField.class).tooltip(),
                true, fieldAt(index, PropertyField.TableField.class).columns(),
                fieldAt(index, PropertyField.TableField.class).nested(), new Row(Map.of()), actionsFor(),
                classNameBase(targetId));
        if (dialog.open() != Window.OK) {
            return;
        }
        List<Row> rows = new ArrayList<>(fieldAt(index, PropertyField.TableField.class).rows().get());
        rows.add(dialog.result());
        applyRows(index, table, rows, rows.size() - 1);
    }

    private void editRow(int index, Table table, String targetId) {
        int sel = table.getSelectionIndex();
        PropertyField.TableField f = fieldAt(index, PropertyField.TableField.class);
        List<Row> rows = new ArrayList<>(f.rows().get());
        if (sel < 0 || sel >= rows.size()) {
            return;
        }
        RowEditDialog dialog = new RowEditDialog(body.getShell(), f.label(), f.tooltip(), false, f.columns(), f.nested(),
                rows.get(sel), actionsFor(), classNameBase(targetId));
        if (dialog.open() != Window.OK) {
            return;
        }
        rows.set(sel, dialog.result());
        applyRows(index, table, rows, sel);
    }

    private void removeRow(int index, Table table) {
        int sel = table.getSelectionIndex();
        List<Row> rows = new ArrayList<>(fieldAt(index, PropertyField.TableField.class).rows().get());
        if (sel < 0 || sel >= rows.size()) {
            return;
        }
        rows.remove(sel);
        applyRows(index, table, rows, Math.min(sel, rows.size() - 1));
    }

    private void moveRow(int index, Table table, int direction) {
        int sel = table.getSelectionIndex();
        List<Row> rows = new ArrayList<>(fieldAt(index, PropertyField.TableField.class).rows().get());
        int to = sel + direction;
        if (sel < 0 || to < 0 || to >= rows.size()) {
            return;
        }
        Collections.swap(rows, sel, to);
        applyRows(index, table, rows, to);
    }

    /** Hands the complete new row list to the setter. {@code select} is the row to select after the refresh. */
    private void applyRows(int index, Table table, List<Row> rows, int select) {
        table.setData(NEXT_SELECTION, select);
        ICommand command = fieldAt(index, PropertyField.TableField.class).setter().apply(List.copyOf(rows));
        if (command == null) {
            table.setData(NEXT_SELECTION, null);
            return;
        }
        host.apply(command);
    }

    /** Text of a cell: the choice label for CHOICE columns, the stored value otherwise (BOOLEAN shows true, false or empty). */
    static String cellText(Column column, Row row) {
        String value = row.get(column.key());
        if (column.kind() == ColumnKind.CHOICE) {
            for (Choice choice : column.choices()) {
                if (choice.value().equals(value)) {
                    return choice.label();
                }
            }
        }
        if (column.kind() == ColumnKind.CLASS && value != null && !value.contains("${") && !value.contains("#{")) {
            // Classes in one diagram usually share a package: the simple (nested) name tells rows apart.
            String simple = value.trim().substring(value.trim().lastIndexOf('.') + 1);
            return simple.replace('$', '.');
        }
        return value;
    }

    private ClassTypeActions actionsFor() {
        return new ClassTypeActions(javaTypes, host.project(), () -> document == null ? null : document.getDom());
    }

    /** Element name, or its id when unnamed: the base of suggested class names. */
    private String classNameBase(String targetId) {
        Element el = targetId.isBlank() ? null : document.findElementById(targetId);
        String name = el == null ? "" : el.getAttribute("name");
        return name.isBlank() ? targetId : name;
    }

    // ================================================================ shared control helpers

    /**
     * A label and a single- or multi-line text bound to {@code current}. Commits on focus-out or Enter
     * (single line) or focus-out or Ctrl+Enter (multi line) when the text differs from {@code current}.
     * Esc restores {@code current}. The text is re-read on every sync unless it has focus.
     */
    private Text textField(Composite parent, int labelWidth, String label, String tooltip, boolean multiline,
                           boolean monospace, boolean editable, Supplier<String> current, Predicate<String> commit) {
        addLabel(parent, label, tooltip, labelWidth, multiline ? SWT.TOP : SWT.CENTER);
        return textValue(parent, tooltip, multiline, monospace, editable, current, commit);
    }

    /** The control part of {@link #textField}: a text in the next grid cell, bound to {@code current}. */
    private Text textValue(Composite parent, String tooltip, boolean multiline, boolean monospace, boolean editable,
                           Supplier<String> current, Predicate<String> commit) {
        int style = multiline ? (SWT.MULTI | SWT.WRAP | SWT.V_SCROLL) : SWT.SINGLE;
        Text text = toolkit.createText(parent, "", style);
        GridData gd = fillWidth(multiline ? SWT.TOP : SWT.CENTER);
        if (multiline) {
            gd.heightHint = 60;
        }
        text.setLayoutData(gd);
        text.setToolTipText(tooltip);
        text.setEnabled(editable);
        if (monospace) {
            text.setFont(JFaceResources.getFont(JFaceResources.TEXT_FONT));
        }
        text.setText(nz(current.get()));
        markShown(text, nz(current.get()));

        Runnable restore = () -> {
            text.setText(nz(current.get()));
            markShown(text, text.getText());
        };
        Runnable tryCommit = () -> {
            if (text.isDisposed() || text.getText().equals(nz(current.get()))) {
                return;
            }
            markShown(text, text.getText());
            if (!commit.test(text.getText())) {
                restore.run();
            }
        };
        text.addListener(SWT.FocusOut, ev -> tryCommit.run());
        text.addListener(SWT.KeyDown, ev -> {
            if (ev.keyCode == SWT.ESC) {
                ev.doit = false;
                restore.run();
            } else if (multiline && (ev.stateMask & SWT.MOD1) != 0
                    && (ev.keyCode == SWT.CR || ev.keyCode == SWT.KEYPAD_CR)) {
                ev.doit = false;
                tryCommit.run();
            }
        });
        if (!multiline) {
            text.addListener(SWT.DefaultSelection, ev -> tryCommit.run());
        }
        syncers.add(() -> syncText(text, nz(current.get())));
        return text;
    }

    /**
     * Shows the model value. A focused control is left alone only while the user has typed past the value it
     * last showed or committed (uncommitted typing). Otherwise it follows the model, with the caret at the end.
     */
    private static void syncText(Text text, String model) {
        if (text.isDisposed() || (text.isFocusControl() && !text.getText().equals(shownText(text)))) {
            return;
        }
        if (!text.getText().equals(model)) {
            text.setText(model);
            text.setSelection(model.length());
        }
        markShown(text, model);
    }

    private static void markShown(Control control, String value) {
        control.setData(SHOWN, value);
    }

    private static String shownText(Control control) {
        return control.getData(SHOWN) instanceof String value ? value : null;
    }

    private void syncCombo(Combo combo, IntSupplier index) {
        showCombo(combo, index.getAsInt());
        syncers.add(() -> {
            if (combo.isDisposed() || (combo.isFocusControl() && !combo.getText().equals(shownText(combo)))) {
                return;
            }
            showCombo(combo, index.getAsInt());
        });
    }

    private static void showCombo(Combo combo, int index) {
        if (index < 0) {
            combo.deselectAll();
        } else {
            combo.select(index);
        }
        markShown(combo, index < 0 ? "" : combo.getItem(index));
    }

    private Combo combo(Composite parent, int style) {
        Combo combo = new Combo(parent, style);
        toolkit.adapt(combo, false, false);
        return combo;
    }

    private void addLabel(Composite parent, String text, String tooltip, int labelWidth, int verticalAlign) {
        Label label = toolkit.createLabel(parent, text);
        label.setToolTipText(tooltip);
        label.setLayoutData(new GridData(SWT.LEFT, verticalAlign, false, false));
        ((GridData) label.getLayoutData()).widthHint = labelWidth;
    }

    @SuppressWarnings("unchecked")
    private <T extends PropertyField> T fieldAt(int index, Class<T> type) {
        return (T) boundFields.get(index);
    }

    // ================================================================ reference entries

    /** One option of a reference combo. The first entry is always "(none)". */
    private record RefEntry(String value, String label) {
    }

    /** "(none)", the listed options, and the current id when no option lists it (marked as undefined). */
    private static List<RefEntry> referenceEntries(PropertyField.ReferenceField f) {
        String current = nz(f.currentId().get());
        List<RefEntry> entries = new ArrayList<>();
        entries.add(new RefEntry("", "(none)"));
        boolean listed = current.isEmpty();
        for (Choice option : f.options().get()) {
            entries.add(new RefEntry(option.value(), referenceLabel(option)));
            listed |= option.value().equals(current);
        }
        if (!listed) {
            // A called process normally lives in another file, so its id is shown as is; for messages, signals
            // and the like an id missing from this file is a dangling reference and says so.
            entries.add(new RefEntry(current, f.kind() == ReferenceKind.PROCESS ? current
                    : current + " (not defined in this file)"));
        }
        return entries;
    }

    static String referenceLabel(Choice option) {
        return option.label().equals(option.value()) ? option.value() : option.label() + " (" + option.value() + ")";
    }

    // ================================================================ DOM and naming helpers

    private String attribute(String elementId, String name) {
        Element el = elementId.isBlank() ? null : document.findElementById(elementId);
        return el == null ? "" : nz(el.getAttribute(name));
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    private static Element findDirectBpmnChild(Element parent, String localName) {
        if (parent == null) {
            return null;
        }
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

    private static String localNameOf(Element el) {
        return el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
    }

    /** Human-readable element type, e.g. "User Task" or "Timer Start Event" (event kind from its definition). */
    static String humanTypeName(Element target) {
        String local = localNameOf(target);
        String base = humanize(local);
        if (!local.endsWith("Event")) {
            return base;
        }
        for (Node c = target.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element el && localNameOf(el).endsWith("EventDefinition")) {
                String kind = localNameOf(el);
                return humanize(kind.substring(0, kind.length() - "EventDefinition".length())) + " " + base;
            }
        }
        return base;
    }

    /** "userTask" to "User Task". */
    static String humanize(String camel) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (i == 0) {
                out.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                out.append(' ').append(c);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
