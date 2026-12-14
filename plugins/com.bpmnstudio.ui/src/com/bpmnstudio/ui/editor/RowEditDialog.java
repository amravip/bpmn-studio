package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.ComboBoxCellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TableViewerEditor;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;

import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.ExpressionFeedback;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.ColumnKind;
import com.bpmnstudio.core.properties.PropertyField.NestedTable;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.ui.BpmnUiActivator;

/**
 * Add or edit one row of a {@link com.bpmnstudio.core.properties.PropertyField.TableField}. One control per column
 * in column order; columns hidden by {@code dependsOn} are excluded from the layout. Cells of hidden columns and
 * the {@code _} bookkeeping keys of the original row are carried through unchanged (hidden columns become "").
 */
final class RowEditDialog extends TitleAreaDialog {

    private static final String SETTINGS_SECTION = "bpmn.rowEditDialog";
    private static final int NESTED_ROWS_VISIBLE = 4;

    private final String label;
    private final String description;
    /** Whether the user changed anything yet; errors are shown only after the first change. */
    private boolean touched;
    private final boolean adding;
    private final List<Column> columns;
    private final NestedTable nested;
    private final Row initial;
    private final ClassTypeActions classActions;
    private final Supplier<List<ExpressionVariable>> variables;
    private final String elementBase;

    private final Map<String, Supplier<String>> values = new LinkedHashMap<>();
    private final List<Slot> slots = new ArrayList<>();
    private final List<Row> nestedRows = new ArrayList<>();
    private Composite form;
    private Control firstControl;
    private TableViewer nestedViewer;
    private Button nestedRemove;
    private Button nestedUp;
    private Button nestedDown;
    private Row result;

    private record Slot(Column column, Control label, Control control) {
    }

    /**
     * @param initial the row being edited, or an empty row when adding
     * @param elementBase element name or id, the base of suggested class names
     * @param variables the expression variables in scope, for the expression cells and their Ctrl+Space proposals
     */
    RowEditDialog(Shell parent, String label, String description, boolean adding, List<Column> columns,
                  NestedTable nested, Row initial, ClassTypeActions classActions, String elementBase,
                  Supplier<List<ExpressionVariable>> variables) {
        super(parent);
        this.label = label;
        this.description = description;
        this.adding = adding;
        this.columns = columns;
        this.nested = nested;
        this.initial = initial;
        this.classActions = classActions;
        this.elementBase = elementBase;
        this.variables = variables;
        if (nested != null) {
            nestedRows.addAll(initial.nested());
        }
        setShellStyle(getShellStyle() | SWT.RESIZE);
    }

    /**
     * Title-case singular name of one row for the dialog title: "Form properties" gives "Form Property",
     * "Execution listeners" gives "Execution Listener".
     */
    static String rowName(String tableLabel) {
        String[] words = tableLabel.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (i == words.length - 1 && words.length > 1 || words.length == 1) {
                if (w.endsWith("ies") && w.length() > 3) {
                    w = w.substring(0, w.length() - 3) + "y";
                } else if (w.endsWith("s") && !w.endsWith("ss") && w.length() > 1) {
                    w = w.substring(0, w.length() - 1);
                }
            }
            if (!w.isEmpty()) {
                sb.append(sb.length() == 0 ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }

    /** The edited row, valid after the dialog closed with OK. */
    Row result() {
        return result;
    }

    @Override
    protected void configureShell(Shell newShell) {
        super.configureShell(newShell);
        newShell.setText((adding ? "Add " : "Edit ") + rowName(label));
    }

    @Override
    protected boolean isResizable() {
        return true;
    }

    @Override
    protected IDialogSettings getDialogBoundsSettings() {
        IDialogSettings root = BpmnUiActivator.getDefault() == null ? null
                : BpmnUiActivator.getDefault().getDialogSettings();
        if (root == null) {
            return null;
        }
        IDialogSettings section = root.getSection(SETTINGS_SECTION);
        return section != null ? section : root.addNewSection(SETTINGS_SECTION);
    }

    /** Longest message, in characters, that the title area shows in full on two lines. */
    private static final int MESSAGE_LIMIT = 150;

    /**
     * The leading whole sentences of a table's help that fit in the title area, which shows about two lines and cuts
     * the rest off mid-word. Backticks mark code in the help popup; a dialog message shows them literally, so they go.
     */
    static String summary(String help) {
        String text = help.replace("`", "").strip();
        if (text.length() <= MESSAGE_LIMIT) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (String sentence : text.split("(?<=\\.)\\s+")) {
            if (out.length() > 0 && out.length() + 1 + sentence.length() > MESSAGE_LIMIT) {
                break;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(sentence);
        }
        return out.toString();
    }

    @Override
    public void create() {
        super.create();
        setTitle((adding ? "Add " : "Edit ") + rowName(label));
        setMessage(description != null && !description.isBlank() ? summary(description)
                : adding ? "Enter the values of the new row." : "Change the values of this row.");
        if (firstControl != null) {
            firstControl.setFocus();
        }
        validate();
    }

    @Override
    protected Control createDialogArea(Composite parent) {
        Composite area = (Composite) super.createDialogArea(parent);
        Composite content = new Composite(area, SWT.NONE);
        content.setLayout(new GridLayout(1, false));
        content.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        form = new Composite(content, SWT.NONE);
        form.setLayout(new GridLayout(2, false));
        form.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        for (Column column : columns) {
            createColumn(column);
        }
        if (nested != null) {
            createNested();
        }
        updateVisibility();
        return area;
    }

    @Override
    protected void createButtonsForButtonBar(Composite parent) {
        super.createButtonsForButtonBar(parent);
        validate();
    }

    @Override
    protected void buttonPressed(int buttonId) {
        if (buttonId == IDialogConstants.OK_ID) {
            Map<String, String> cells = mergeCells(initial.cells(), columns, currentValues());
            List<Row> nestedOut = nested == null ? initial.nested()
                    : nestedRows.stream()
                            .map(r -> new Row(mergeCells(r.cells(), nested.columns(), r.cells()), r.nested()))
                            .toList();
            result = new Row(cells, nestedOut);
        }
        super.buttonPressed(buttonId);
    }

    // ================================================================ columns

    private void createColumn(Column column) {
        Composite header = new Composite(form, SWT.NONE);
        GridLayout headerLayout = new GridLayout(2, false);
        headerLayout.marginWidth = 0;
        headerLayout.marginHeight = 0;
        headerLayout.horizontalSpacing = 4;
        header.setLayout(headerLayout);
        header.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        Label name = new Label(header, SWT.NONE);
        name.setText(column.header());
        name.setToolTipText(column.tooltip());
        name.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));

        String current = initial.get(column.key());
        // A new row starts on the first option of a choice that has no empty value (e.g. event "start",
        // type "Java class"), so the common case needs no extra click.
        if (adding && current.isEmpty() && column.kind() == ColumnKind.CHOICE && !column.choices().isEmpty()
                && column.choices().stream().noneMatch(c -> c.value().isEmpty())) {
            current = column.choices().get(0).value();
        }
        Control control;
        if (column.kind() == ColumnKind.CHOICE || column.kind() == ColumnKind.BOOLEAN) {
            control = createCombo(column, current);
        } else if (column.kind() == ColumnKind.CLASS) {
            control = createClassRow(column, current);
        } else if (column.kind() == ColumnKind.EXPRESSION) {
            control = createExpressionRow(column, current);
        } else if (column.kind() == ColumnKind.VARIABLE) {
            control = createVariableCombo(column, current);
        } else {
            Text text = new Text(form, SWT.SINGLE | SWT.BORDER);
            text.setText(current);
            text.setToolTipText(column.tooltip());
            FieldHelp.attach(text, column.header(), column.tooltip());
            text.addModifyListener(e -> onChange());
            text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            values.put(column.key(), text::getText);
            if (firstControl == null) {
                firstControl = text;
            }
            control = text;
        }
        slots.add(new Slot(column, header, control));
    }

    /**
     * An expression cell: the text in the monospace font, the expression marker and an Edit... button that opens the
     * expression editor. Ctrl+Space proposes the expression variables.
     */
    private Composite createExpressionRow(Column column, String current) {
        Composite row = new Composite(form, SWT.NONE);
        GridLayout layout = new GridLayout(3, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        layout.horizontalSpacing = 4;
        row.setLayout(layout);
        row.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Text text = new Text(row, SWT.SINGLE | SWT.BORDER);
        text.setFont(JFaceResources.getFont(JFaceResources.TEXT_FONT));
        text.setText(current);
        text.setToolTipText(column.tooltip());
        text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        text.addModifyListener(e -> onChange());
        values.put(column.key(), text::getText);
        FieldHelp.attach(text, column.header(), column.tooltip());
        ExpressionContentAssist.install(text, true, () -> variables.get(), () -> List.of());

        Label marker = new Label(row, SWT.NONE);
        marker.setText("${}");
        marker.setForeground(JFaceResources.getColorRegistry().get(JFacePreferences.QUALIFIER_COLOR));
        marker.setToolTipText("Expression: evaluated when it is used. Ctrl+Space lists the variables in scope.");
        marker.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));

        Button edit = new Button(row, SWT.PUSH);
        edit.setText("Edit...");
        edit.setToolTipText("Edit expression (Ctrl+Space)");
        edit.addListener(SWT.Selection, e -> {
            ExpressionEditorDialog dialog = new ExpressionEditorDialog(getShell(), column.header(), text.getText(),
                    variables.get(), ExpressionFeedback::braces, ExpressionSnippets.forField(column.header()));
            if (dialog.open() == Window.OK && dialog.getResult() != null) {
                text.setText(dialog.getResult());
                text.setFocus();
            }
        });
        if (firstControl == null) {
            firstControl = text;
        }
        return row;
    }

    private Combo createCombo(Column column, String current) {
        List<Choice> options = comboOptions(column, current);
        Combo combo = new Combo(form, SWT.DROP_DOWN | SWT.READ_ONLY);
        for (Choice option : options) {
            combo.add(option.label());
        }
        combo.select(comboIndex(options, current));
        combo.setToolTipText(column.tooltip());
        combo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        combo.addSelectionListener(new org.eclipse.swt.events.SelectionAdapter() {
            @Override
            public void widgetSelected(org.eclipse.swt.events.SelectionEvent e) {
                onChange();
            }
        });
        values.put(column.key(), () -> combo.getSelectionIndex() < 0 ? ""
                : options.get(combo.getSelectionIndex()).value());
        if (firstControl == null) {
            firstControl = combo;
        }
        return combo;
    }

    /**
     * A variable name: an editable combo. The user types any name, or picks one of the suggested variables with the
     * arrow keys or the drop-down, as with every other native combo. Hover and F1 show the column help.
     */
    private Combo createVariableCombo(Column column, String current) {
        Combo combo = new Combo(form, SWT.DROP_DOWN);
        for (Choice suggestion : column.choices()) {
            combo.add(suggestion.value());
        }
        combo.setText(current);
        combo.setToolTipText(column.tooltip());
        FieldHelp.attach(combo, column.header(), column.tooltip());
        combo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        combo.addModifyListener(e -> onChange());
        values.put(column.key(), combo::getText);
        if (firstControl == null) {
            firstControl = combo;
        }
        return combo;
    }

    /** Text, Browse... and New... for a class name, as in the ClassField. */
    private Composite createClassRow(Column column, String current) {
        Composite row = new Composite(form, SWT.NONE);
        GridLayout layout = new GridLayout(3, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        row.setLayout(layout);
        row.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Text text = new Text(row, SWT.SINGLE | SWT.BORDER);
        text.setFont(JFaceResources.getFont(JFaceResources.TEXT_FONT));
        text.setText(current);
        text.setToolTipText(column.tooltip());
        text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        text.addModifyListener(e -> onChange());
        values.put(column.key(), text::getText);

        Button browse = new Button(row, SWT.PUSH);
        browse.setText("Browse...");
        browse.setToolTipText(classActions.browseTooltip());
        browse.setEnabled(classActions.canBrowse());
        browse.addListener(SWT.Selection, e -> {
            String fqn = classActions.browse(getShell(), column.supertypes(), text.getText());
            if (fqn != null) {
                text.setText(fqn);
            }
        });

        Button create = new Button(row, SWT.PUSH);
        create.setText("New...");
        create.setToolTipText(classActions.canCreate()
                ? "Create a class implementing the supertypes, with method stubs."
                : (classActions.canBrowse() ? ClassTypeActions.NEEDS_JAVA_PROJECT : ClassTypeActions.NEEDS_JDT));
        create.setEnabled(classActions.canCreate());
        create.addListener(SWT.Selection, e -> {
            String fqn = classActions.create(getShell(), column.supertypes(),
                    ClassTypeActions.suggestName(elementBase, column.supertypes()), text.getText());
            if (fqn != null) {
                text.setText(fqn);
            }
        });
        if (firstControl == null) {
            firstControl = text;
        }
        return row;
    }

    // ================================================================ nested table

    private void createNested() {
        Label title = new Label(form, SWT.NONE);
        title.setText(nested.label());
        title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));

        Composite area = new Composite(form, SWT.NONE);
        GridLayout layout = new GridLayout(2, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        area.setLayout(layout);
        area.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true, 2, 1));

        Composite tableHost = new Composite(area, SWT.NONE);
        TableColumnLayout columnLayout = new TableColumnLayout();
        tableHost.setLayout(columnLayout);
        nestedViewer = new TableViewer(tableHost, SWT.FULL_SELECTION | SWT.BORDER);
        Table table = nestedViewer.getTable();
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        GridData hostData = new GridData(SWT.FILL, SWT.FILL, true, true);
        hostData.heightHint = table.getItemHeight() * NESTED_ROWS_VISIBLE + table.getHeaderHeight() + 4;
        hostData.widthHint = 300;
        tableHost.setLayoutData(hostData);

        for (Column column : nested.columns()) {
            TableViewerColumn viewerColumn = new TableViewerColumn(nestedViewer, SWT.NONE);
            viewerColumn.getColumn().setText(column.header());
            columnLayout.setColumnData(viewerColumn.getColumn(), new ColumnWeightData(1, 80, true));
            viewerColumn.setLabelProvider(new ColumnLabelProvider() {
                @Override
                public String getText(Object element) {
                    return PropertiesPanel.cellText(column, (Row) element);
                }
            });
            viewerColumn.setEditingSupport(nestedEditing(column));
        }
        nestedViewer.setContentProvider(ArrayContentProvider.getInstance());
        nestedViewer.setInput(nestedRows);
        TableViewerEditor.create(nestedViewer, new ColumnViewerEditorActivationStrategy(nestedViewer),
                ColumnViewerEditor.TABBING_HORIZONTAL | ColumnViewerEditor.TABBING_MOVE_TO_ROW_NEIGHBOR
                        | ColumnViewerEditor.KEYBOARD_ACTIVATION);
        nestedViewer.addSelectionChangedListener(e -> updateNestedButtons());

        Composite bar = new Composite(area, SWT.NONE);
        GridLayout barLayout = new GridLayout(1, true);
        barLayout.marginWidth = 0;
        barLayout.marginHeight = 0;
        bar.setLayout(barLayout);
        bar.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, false, false));
        Button add = button(bar, "Add...");
        add.addListener(SWT.Selection, e -> addNestedRow());
        nestedRemove = button(bar, "Remove");
        nestedRemove.addListener(SWT.Selection, e -> removeNestedRow());
        nestedUp = button(bar, "Up");
        nestedUp.addListener(SWT.Selection, e -> moveNestedRow(-1));
        nestedDown = button(bar, "Down");
        nestedDown.addListener(SWT.Selection, e -> moveNestedRow(1));
        updateNestedButtons();
        if (firstControl == null) {
            firstControl = table;
        }
    }

    private static Button button(Composite parent, String text) {
        Button b = new Button(parent, SWT.PUSH);
        b.setText(text);
        b.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        return b;
    }

    private EditingSupport nestedEditing(Column column) {
        return new EditingSupport(nestedViewer) {
            @Override
            protected boolean canEdit(Object element) {
                return true;
            }

            @Override
            protected CellEditor getCellEditor(Object element) {
                Table table = nestedViewer.getTable();
                if (column.kind() == ColumnKind.CHOICE || column.kind() == ColumnKind.BOOLEAN) {
                    List<Choice> options = comboOptions(column, ((Row) element).get(column.key()));
                    return new ComboBoxCellEditor(table,
                            options.stream().map(Choice::label).toArray(String[]::new), SWT.READ_ONLY);
                }
                return new TextCellEditor(table);
            }

            @Override
            protected Object getValue(Object element) {
                String value = ((Row) element).get(column.key());
                if (column.kind() == ColumnKind.CHOICE || column.kind() == ColumnKind.BOOLEAN) {
                    return comboIndex(comboOptions(column, value), value);
                }
                return value;
            }

            @Override
            protected void setValue(Object element, Object value) {
                Row row = (Row) element;
                String newValue;
                if (value instanceof Integer index) {
                    List<Choice> options = comboOptions(column, row.get(column.key()));
                    newValue = index >= 0 && index < options.size() ? options.get(index).value() : "";
                } else {
                    newValue = String.valueOf(value);
                }
                if (newValue.equals(row.get(column.key()))) {
                    return;
                }
                Map<String, String> cells = new LinkedHashMap<>(row.cells());
                cells.put(column.key(), newValue);
                int at = identityIndex(nestedRows, row);
                if (at >= 0) {
                    nestedRows.set(at, new Row(mergeCells(row.cells(), nested.columns(), cells), row.nested()));
                    nestedViewer.refresh();
                    touched = true;
                    validate();
                }
            }
        };
    }

    private void addNestedRow() {
        Row added = new Row(Map.of());
        nestedRows.add(added);
        nestedViewer.refresh();
        nestedViewer.setSelection(new StructuredSelection(added), true);
        nestedViewer.editElement(added, 0);
        touched = true;
        validate();
    }

    private void removeNestedRow() {
        int at = nestedViewer.getTable().getSelectionIndex();
        if (at >= 0) {
            nestedRows.remove(at);
            nestedViewer.refresh();
            updateNestedButtons();
            touched = true;
            validate();
        }
    }

    private void moveNestedRow(int direction) {
        int at = nestedViewer.getTable().getSelectionIndex();
        int to = at + direction;
        if (at < 0 || to < 0 || to >= nestedRows.size()) {
            return;
        }
        Row moved = nestedRows.remove(at);
        nestedRows.add(to, moved);
        nestedViewer.refresh();
        nestedViewer.setSelection(new StructuredSelection(moved), true);
        updateNestedButtons();
    }

    private void updateNestedButtons() {
        if (nestedViewer == null || nestedViewer.getTable().isDisposed()) {
            return;
        }
        int at = nestedViewer.getTable().getSelectionIndex();
        boolean has = at >= 0;
        nestedRemove.setEnabled(has);
        nestedUp.setEnabled(has && at > 0);
        nestedDown.setEnabled(has && at < nestedRows.size() - 1);
    }

    // ================================================================ visibility and validation

    private void onChange() {
        touched = true;
        updateVisibility();
        validate();
    }

    /** Shows or hides the columns whose {@code dependsOn} condition holds, then re-lays out the dialog. */
    private void updateVisibility() {
        Map<String, String> current = currentValues();
        boolean changed = false;
        for (Slot slot : slots) {
            boolean shown = slot.column().isVisibleFor(current);
            if (slot.control().getVisible() != shown) {
                setShown(slot.label(), shown);
                setShown(slot.control(), shown);
                changed = true;
            }
        }
        if (changed && form != null && !form.isDisposed()) {
            form.getShell().layout(true, true);
        }
    }

    private static void setShown(Control control, boolean shown) {
        ((GridData) control.getLayoutData()).exclude = !shown;
        control.setVisible(shown);
    }

    private void validate() {
        String error = null;
        Map<String, String> current = currentValues();
        for (Slot slot : slots) {
            Column column = slot.column();
            if (column.required() && column.isVisibleFor(current)
                    && current.getOrDefault(column.key(), "").isBlank()) {
                error = column.header() + " is required.";
                break;
            }
        }
        if (error == null && nested != null) {
            outer:
            for (Row row : nestedRows) {
                for (Column column : nested.columns()) {
                    if (column.required() && column.isVisibleFor(row.cells()) && row.get(column.key()).isBlank()) {
                        error = nested.label() + ": " + column.header() + " is required.";
                        break outer;
                    }
                }
            }
        }
        // Eclipse convention: an untouched dialog shows its description, not an error; OK stays disabled.
        setErrorMessage(touched ? error : null);
        Button ok = getButton(IDialogConstants.OK_ID);
        if (ok != null) {
            ok.setEnabled(error == null);
        }
    }

    private Map<String, String> currentValues() {
        Map<String, String> out = new LinkedHashMap<>();
        values.forEach((key, value) -> out.put(key, value.get()));
        return out;
    }

    // ================================================================ shared rules

    /**
     * Options of a BOOLEAN or CHOICE column for the combo: the column's choices, "(none)" or "(default)" for the empty
     * value, and the current value when no option lists it (marked as not in the list).
     */
    static List<Choice> comboOptions(Column column, String current) {
        List<Choice> options = new ArrayList<>();
        if (column.kind() == ColumnKind.BOOLEAN) {
            options.add(new Choice("", "(default)"));
            options.add(new Choice("true", "true"));
            options.add(new Choice("false", "false"));
        } else {
            if (column.choices().stream().noneMatch(c -> c.value().isEmpty())) {
                options.add(new Choice("", "(none)"));
            }
            options.addAll(column.choices());
        }
        String value = current == null ? "" : current;
        if (!value.isEmpty() && options.stream().noneMatch(c -> c.value().equals(value))) {
            options.add(new Choice(value, value + " (not in list)"));
        }
        return options;
    }

    private static int comboIndex(List<Choice> options, String value) {
        String v = value == null ? "" : value;
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).value().equals(v)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Cells for a saved row: the old cells (including {@code _} bookkeeping keys) with every column key set from
     * {@code values}, or to "" when the column is hidden by its {@code dependsOn} condition.
     */
    static Map<String, String> mergeCells(Map<String, String> old, List<Column> columns, Map<String, String> values) {
        Map<String, String> out = new LinkedHashMap<>(old);
        for (Column column : columns) {
            boolean visible = column.isVisibleFor(values);
            out.put(column.key(), visible ? values.getOrDefault(column.key(), "") : "");
        }
        return out;
    }

    private static int identityIndex(List<Row> rows, Row row) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) == row) {
                return i;
            }
        }
        return -1;
    }
}
