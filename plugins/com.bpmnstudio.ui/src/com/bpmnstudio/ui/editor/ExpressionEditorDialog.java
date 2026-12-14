package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.PropertyField.Feedback;
import com.bpmnstudio.ui.BpmnUiActivator;
import com.bpmnstudio.ui.editor.ExpressionSnippets.Snippet;

/**
 * Large editor for an expression field: a monospace text with highlighting of the expression delimiters, strings and
 * operators, a filterable list of the variables in scope (grouped by source), and a snippets menu.
 *
 * <p>Double-clicking a variable, pressing Enter on it, or Insert inserts it at the caret, as the bare name inside an
 * expression and as {@code ${name}} outside one. The message area shows the live feedback of the field. OK returns the
 * text, which the caller applies with one undoable command; Cancel (or Esc) discards it. The size is remembered.
 */
final class ExpressionEditorDialog extends TitleAreaDialog {

    private static final String SETTINGS_SECTION = "bpmn.expressionEditor";
    private static final String SUMMARY = "Write a JUEL or Java-style expression. Variables and snippets are on the right"
            + " and below.";

    /** One group of the variable list: the source and its variables. */
    private record Group(String source, List<ExpressionVariable> items) {
    }

    private final String fieldLabel;
    private final String initial;
    private final List<ExpressionVariable> variables;
    private final Function<String, Feedback> feedback;
    private final List<Snippet> snippets;
    private StyledText editor;
    private Text filter;
    private TreeViewer tree;
    private String result;

    /**
     * @param fieldLabel the label of the field, shown in the title
     * @param initial the current text of the field
     * @param variables the variables in scope, already merged and de-duplicated
     * @param feedback the live check of the field, or null for none
     * @param snippets the snippets offered in the snippets menu
     */
    ExpressionEditorDialog(Shell parent, String fieldLabel, String initial, List<ExpressionVariable> variables,
                           Function<String, Feedback> feedback, List<Snippet> snippets) {
        super(parent);
        this.fieldLabel = fieldLabel == null ? "" : fieldLabel;
        this.initial = initial == null ? "" : initial;
        this.variables = List.copyOf(variables);
        this.feedback = feedback;
        this.snippets = List.copyOf(snippets);
    }

    /** The text to apply, or null when the dialog was cancelled. */
    String getResult() {
        return result;
    }

    @Override
    protected void configureShell(Shell newShell) {
        super.configureShell(newShell);
        newShell.setText("Edit expression: " + fieldLabel);
    }

    @Override
    protected boolean isResizable() {
        return true;
    }

    @Override
    protected Point getInitialSize() {
        return new Point(780, 480);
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

    @Override
    public void create() {
        super.create();
        setTitle(fieldLabel);
        setMessage(SUMMARY, IMessageProvider.NONE);
        updateFeedback();
        editor.setFocus();
        editor.setCaretOffset(editor.getCharCount());
    }

    @Override
    protected Control createDialogArea(Composite parent) {
        Composite area = (Composite) super.createDialogArea(parent);
        Composite content = new Composite(area, SWT.NONE);
        content.setLayout(new GridLayout(1, false));
        content.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        SashForm split = new SashForm(content, SWT.HORIZONTAL);
        split.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Composite left = new Composite(split, SWT.NONE);
        left.setLayout(zeroMargins(new GridLayout(1, false)));
        Label caption = new Label(left, SWT.NONE);
        caption.setText("Expression");
        editor = new StyledText(left, SWT.MULTI | SWT.WRAP | SWT.V_SCROLL | SWT.BORDER);
        editor.setFont(JFaceResources.getFont(JFaceResources.TEXT_FONT));
        editor.setText(initial);
        editor.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        editor.addModifyListener(e -> onEdit());
        Composite leftBar = new Composite(left, SWT.NONE);
        leftBar.setLayout(zeroMargins(new GridLayout(1, false)));
        leftBar.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false));
        Button snippetsButton = new Button(leftBar, SWT.PUSH);
        snippetsButton.setText("Snippets...");
        snippetsButton.setToolTipText("Insert a common expression pattern at the caret.");
        snippetsButton.addListener(SWT.Selection, e -> showSnippets(snippetsButton));

        Composite right = new Composite(split, SWT.NONE);
        right.setLayout(zeroMargins(new GridLayout(1, false)));
        Label varsCaption = new Label(right, SWT.NONE);
        varsCaption.setText("Variables");
        filter = new Text(right, SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL);
        filter.setMessage("Filter variables");
        filter.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        filter.addModifyListener(e -> refreshVariables());
        tree = new TreeViewer(right, SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
        tree.getTree().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        tree.setContentProvider(new VariableContent());
        tree.setLabelProvider(new ColumnLabelProvider() {
            @Override
            public String getText(Object element) {
                if (element instanceof Group g) {
                    return g.source();
                }
                ExpressionVariable v = (ExpressionVariable) element;
                return v.type().isBlank() ? v.name() : v.name() + "  (" + v.type() + ")";
            }

            @Override
            public String getToolTipText(Object element) {
                if (element instanceof ExpressionVariable v && !v.description().isBlank()) {
                    return v.description();
                }
                return null;
            }
        });
        ColumnViewerToolTipSupport.enableFor(tree);
        tree.addDoubleClickListener(e -> insertSelectedVariable());
        tree.getTree().addListener(SWT.DefaultSelection, e -> insertSelectedVariable());
        Button insert = new Button(right, SWT.PUSH);
        insert.setText("Insert");
        insert.setToolTipText("Insert the selected variable at the caret.");
        insert.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        insert.addListener(SWT.Selection, e -> insertSelectedVariable());

        split.setWeights(new int[] {3, 2});
        onEdit();
        refreshVariables();
        return area;
    }

    @Override
    protected void buttonPressed(int buttonId) {
        if (buttonId == IDialogConstants.OK_ID) {
            result = editor.getText();
        }
        super.buttonPressed(buttonId);
    }

    // ================================================================ editor

    private void onEdit() {
        Color muted = JFaceResources.getColorRegistry().get(JFacePreferences.QUALIFIER_COLOR);
        Color string = JFaceResources.getColorRegistry().get(JFacePreferences.HYPERLINK_COLOR);
        StyleRange[] ranges = ExpressionAssist.highlight(editor.getText(), muted, string);
        editor.setStyleRanges(ranges);
        updateFeedback();
    }

    private void updateFeedback() {
        Feedback f = feedback == null ? null : feedback.apply(editor.getText());
        if (f == null) {
            setMessage(SUMMARY, IMessageProvider.NONE);
            return;
        }
        int type = switch (f.level()) {
            case ERROR -> IMessageProvider.ERROR;
            case WARNING -> IMessageProvider.WARNING;
            default -> IMessageProvider.INFORMATION;
        };
        setMessage(f.message(), type);
    }

    private void insertSelectedVariable() {
        Object selected = ((IStructuredSelection) tree.getSelection()).getFirstElement();
        if (selected instanceof ExpressionVariable v) {
            insertText(ExpressionAssist.insertion(v.name(), editor.getText(), editor.getSelectionRange().x));
        }
    }

    /** Replaces the selection (or inserts at the caret) and places the caret after the inserted text. */
    private void insertText(String text) {
        Point sel = editor.getSelectionRange();
        editor.replaceTextRange(sel.x, sel.y, text);
        editor.setCaretOffset(sel.x + text.length());
        editor.setFocus();
    }

    private void showSnippets(Button anchor) {
        Display display = anchor.getDisplay();
        Menu menu = new Menu(getShell(), SWT.POP_UP);
        for (Snippet snippet : snippets) {
            MenuItem item = new MenuItem(menu, SWT.PUSH);
            item.setText(snippet.label() + "    " + snippet.template());
            item.addListener(SWT.Selection, e -> insertText(snippet.template()));
        }
        menu.addListener(SWT.Hide, e -> display.asyncExec(() -> {
            if (!menu.isDisposed()) {
                menu.dispose();
            }
        }));
        Point at = anchor.toDisplay(0, anchor.getSize().y);
        menu.setLocation(at);
        menu.setVisible(true);
    }

    // ================================================================ variables

    private void refreshVariables() {
        String needle = filter.getText().trim().toLowerCase(Locale.ROOT);
        Map<String, List<ExpressionVariable>> bySource = new LinkedHashMap<>();
        for (ExpressionVariable v : variables) {
            boolean match = needle.isEmpty() || v.name().toLowerCase(Locale.ROOT).contains(needle)
                    || v.description().toLowerCase(Locale.ROOT).contains(needle);
            if (match) {
                bySource.computeIfAbsent(v.source(), k -> new ArrayList<>()).add(v);
            }
        }
        List<Group> groups = new ArrayList<>();
        bySource.forEach((source, items) -> groups.add(new Group(source, List.copyOf(items))));
        tree.setInput(groups);
        tree.expandAll();
    }

    /** Groups are the top level; the variables of a group are its children. */
    private static final class VariableContent implements ITreeContentProvider {

        @Override
        public Object[] getElements(Object inputElement) {
            return inputElement instanceof List<?> list ? list.toArray() : new Object[0];
        }

        @Override
        public Object[] getChildren(Object parentElement) {
            return parentElement instanceof Group g ? g.items().toArray() : new Object[0];
        }

        @Override
        public Object getParent(Object element) {
            return null;
        }

        @Override
        public boolean hasChildren(Object element) {
            return element instanceof Group g && !g.items().isEmpty();
        }

        @Override
        public void dispose() {
        }

        @Override
        public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
        }
    }

    private static GridLayout zeroMargins(GridLayout layout) {
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        return layout;
    }
}
