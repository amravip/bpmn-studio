package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.jface.fieldassist.ContentProposal;
import org.eclipse.jface.fieldassist.ContentProposalAdapter;
import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.jface.fieldassist.IContentProposalProvider;
import org.eclipse.jface.fieldassist.IControlContentAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;

import com.bpmnstudio.core.properties.ExpressionVariable;

/**
 * Ctrl+Space proposals for a text field: the expression variables of the element and, for condition languages, the
 * languages the engine knows. Accepting a proposal replaces the identifier typed before the caret.
 */
final class ExpressionContentAssist {

    private ExpressionContentAssist() {
    }

    /**
     * Installs the proposals on a single or multi-line text. {@code includeVariables} adds the expression variables;
     * the suggestions (for example condition languages) are always offered. Nothing is installed when both are off.
     */
    static void install(Text text, boolean includeVariables, Supplier<List<ExpressionVariable>> variables,
                        Supplier<List<String>> suggestions) {
        if (!includeVariables && suggestions.get().isEmpty()) {
            return;
        }
        IContentProposalProvider provider = (contents, position) -> proposals(contents, position,
                includeVariables ? variables.get() : List.of(), suggestions.get());
        ContentProposalAdapter adapter = new ContentProposalAdapter(text, new WordContentAdapter(), provider,
                KeyStroke.getInstance(SWT.CTRL, ' '), null);
        adapter.setProposalAcceptanceStyle(ContentProposalAdapter.PROPOSAL_REPLACE);
        adapter.setFilterStyle(ContentProposalAdapter.FILTER_NONE);
        adapter.setPropagateKeys(true);
    }

    /** The proposals for the identifier that ends at {@code position}. */
    static IContentProposal[] proposals(String contents, int position, List<ExpressionVariable> variables,
                                        List<String> languages) {
        int start = ExpressionAssist.wordStart(contents, position);
        String prefix = contents.substring(start, Math.min(position, contents.length())).toLowerCase(Locale.ROOT);
        boolean inside = ExpressionAssist.insideExpression(contents, position);
        List<IContentProposal> out = new ArrayList<>();
        for (ExpressionVariable v : variables) {
            if (v.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                String label = v.name() + (v.type().isBlank() ? "" : "  (" + v.type() + ")");
                String description = (v.description().isBlank() ? "" : v.description() + " ") + "[" + v.source() + "]";
                out.add(new ContentProposal(ExpressionAssist.insertion(v.name(), contents, position), label,
                        description));
            }
        }
        for (String language : languages) {
            if (language.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                out.add(new ContentProposal(language, language, "Condition language known to the engine."));
            }
        }
        return out.toArray(IContentProposal[]::new);
    }

    /**
     * Control access for a {@link Text}: an accepted proposal replaces the identifier before the caret instead of being
     * inserted next to it.
     */
    private static final class WordContentAdapter implements IControlContentAdapter {

        @Override
        public String getControlContents(Control control) {
            return ((Text) control).getText();
        }

        @Override
        public void setControlContents(Control control, String text, int cursorPosition) {
            Text t = (Text) control;
            t.setText(text);
            t.setSelection(Math.min(cursorPosition, text.length()));
        }

        @Override
        public void insertControlContents(Control control, String text, int cursorPosition) {
            Text t = (Text) control;
            int caret = t.getCaretPosition();
            int start = ExpressionAssist.wordStart(t.getText(), caret);
            t.setSelection(start, caret);
            t.insert(text);
        }

        @Override
        public int getCursorPosition(Control control) {
            return ((Text) control).getCaretPosition();
        }

        @Override
        public Rectangle getInsertionBounds(Control control) {
            return new Rectangle(0, 0, 1, control.getSize().y);
        }

        @Override
        public void setCursorPosition(Control control, int index) {
            ((Text) control).setSelection(index);
        }
    }
}
