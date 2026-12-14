package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.DocumentEvent;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.IUndoManager;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.TextViewerUndoManager;
import org.eclipse.jface.text.presentation.PresentationReconciler;
import org.eclipse.jface.text.rules.DefaultDamagerRepairer;
import org.eclipse.jface.text.rules.FastPartitioner;
import org.eclipse.jface.text.rules.IPredicateRule;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.ITokenScanner;
import org.eclipse.jface.text.rules.MultiLineRule;
import org.eclipse.jface.text.rules.RuleBasedPartitionScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.jface.text.source.CompositeRuler;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.LineNumberRulerColumn;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.text.source.SourceViewerConfiguration;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

/**
 * The XML Source page: a JFace {@link SourceViewer} with a line-number margin and XML syntax colouring (tags,
 * attribute names, attribute values, comments and CDATA sections). The colours come from a light or a dark palette,
 * chosen from the editor's background so the view follows the Eclipse theme.
 *
 * <p>The viewer is a plain text view for XML: it does not parse or validate. Applying the text to the diagram is the
 * editor's job, and it keeps the previous diagram when the XML is invalid.
 */
final class XmlSourceViewer {

    private static final String PARTITIONING = "__bpmn_xml_partitioning";
    private static final String TAG = "__bpmn_xml_tag";
    private static final String COMMENT = "__bpmn_xml_comment";
    private static final String CDATA = "__bpmn_xml_cdata";
    private static final String[] CONTENT_TYPES = {IDocument.DEFAULT_CONTENT_TYPE, TAG, COMMENT, CDATA};

    private final LocalResourceManager colors = new LocalResourceManager(JFaceResources.getResources());
    private final TextViewerUndoManager undoManager = new TextViewerUndoManager(100);
    private final Document document = new Document();
    private final Palette palette;
    private final SourceViewer viewer;

    /** Syntax colours for one theme, and the background of a line with an XML error. */
    private record Palette(Color tagName, Color attributeName, Color attributeValue, Color comment, Color cdata,
            Color problemLine) {
    }

    /** The 0-based line shown with the error background, or -1. Any edit clears it: the error may be fixed. */
    private int problemLine = -1;

    XmlSourceViewer(Composite parent, boolean dark) {
        this.palette = createPalette(dark);
        // Comments and CDATA sections can span lines, so they are partitions of their own; ordinary markup is a tag
        // partition (one '<' to '>') that the tag scanner colours; text between tags keeps the default colour.
        RuleBasedPartitionScanner partitionScanner = new RuleBasedPartitionScanner();
        IPredicateRule[] rules = {
            new MultiLineRule("<!--", "-->", new Token(COMMENT)),
            new MultiLineRule("<![CDATA[", "]]>", new Token(CDATA)),
            new MultiLineRule("<", ">", new Token(TAG))
        };
        partitionScanner.setPredicateRules(rules);
        partitionScanner.setDefaultReturnToken(new Token(IDocument.DEFAULT_CONTENT_TYPE));
        FastPartitioner partitioner = new FastPartitioner(partitionScanner, CONTENT_TYPES);
        document.setDocumentPartitioner(PARTITIONING, partitioner);
        partitioner.connect(document);

        CompositeRuler ruler = new CompositeRuler();
        LineNumberRulerColumn lineNumbers = new LineNumberRulerColumn();
        lineNumbers.setForeground(JFaceResources.getColorRegistry().get(JFacePreferences.QUALIFIER_COLOR));
        ruler.addDecorator(0, lineNumbers);
        viewer = new SourceViewer(parent, ruler, SWT.V_SCROLL | SWT.H_SCROLL | SWT.MULTI | SWT.BORDER);
        viewer.configure(new Configuration());
        viewer.setDocument(document);
        // Ctrl+Z and Ctrl+Y act on the text, as they did in the plain text box this view replaces. The diagram's own
        // undo stays on the toolbar and in the Edit menu.
        viewer.getTextWidget().addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if ((e.stateMask & SWT.CTRL) == 0) {
                    return;
                }
                boolean redo = e.keyCode == 'y' || (e.keyCode == 'z' && (e.stateMask & SWT.SHIFT) != 0);
                if (redo && viewer.canDoOperation(ITextOperationTarget.REDO)) {
                    viewer.doOperation(ITextOperationTarget.REDO);
                    e.doit = false;
                } else if (!redo && e.keyCode == 'z' && viewer.canDoOperation(ITextOperationTarget.UNDO)) {
                    viewer.doOperation(ITextOperationTarget.UNDO);
                    e.doit = false;
                }
            }
        });
        // After the widget has the new text: the marked line may have moved or been fixed, so the mark goes.
        viewer.getTextWidget().addModifyListener(e -> clearProblemLine());
    }

    /** Gives a 1-based line the error background, until the next change of the text. */
    void markProblemLine(int line) {
        clearProblemLine();
        StyledText text = viewer.getTextWidget();
        int index = line - 1;
        if (index >= 0 && index < text.getLineCount()) {
            text.setLineBackground(index, 1, palette.problemLine());
            problemLine = index;
        }
    }

    private void clearProblemLine() {
        StyledText text = viewer.getTextWidget();
        // StyledText moves line backgrounds with inserted or deleted lines, so clear every line, not just the index.
        if (problemLine >= 0 && !text.isDisposed()) {
            text.setLineBackground(0, text.getLineCount(), null);
        }
        problemLine = -1;
    }

    private Palette createPalette(boolean dark) {
        if (dark) {
            return new Palette(
                    color(0x56, 0x9c, 0xd6), color(0x9c, 0xdc, 0xfe), color(0xce, 0x91, 0x78),
                    color(0x6a, 0x99, 0x55), color(0xb5, 0xce, 0xa8), color(0x5a, 0x1e, 0x1e));
        }
        return new Palette(
                color(0x80, 0x00, 0x00), color(0x7f, 0x00, 0x7f), color(0x2a, 0x00, 0xff),
                color(0x3f, 0x7f, 0x5f), color(0x00, 0x5a, 0x2b), color(0xfd, 0xe2, 0xe2));
    }

    private Color color(int red, int green, int blue) {
        return colors.createColor(new RGB(red, green, blue));
    }

    /** The composite that holds the line-number margin and the text; lay it out in the page. */
    Control getControl() {
        return viewer.getControl();
    }

    StyledText getTextWidget() {
        return viewer.getTextWidget();
    }

    String getText() {
        return document.get();
    }

    /**
     * Replaces the whole text. A programmatic replacement is not an edit the user made, so the undo history is
     * reset afterwards and Ctrl+Z cannot bring back an older version of the file.
     */
    void setText(String text) {
        if (!text.equals(document.get())) {
            document.set(text);
        }
        undoManager.reset();
    }

    /** Calls {@code onChange} after every change of the text, typed or programmatic. */
    void addChangeListener(Runnable onChange) {
        document.addDocumentListener(new IDocumentListener() {
            @Override
            public void documentAboutToBeChanged(DocumentEvent event) {
                // nothing to record before the change
            }

            @Override
            public void documentChanged(DocumentEvent event) {
                onChange.run();
            }
        });
    }

    void setEditable(boolean editable) {
        viewer.setEditable(editable);
    }

    /** Moves the caret to a 1-based line and column (clamped to the text) and scrolls it into view. */
    void revealLine(int line, int column) {
        try {
            int lineIndex = Math.max(0, Math.min(line - 1, document.getNumberOfLines() - 1));
            int lineOffset = document.getLineOffset(lineIndex);
            int lineLength = document.getLineLength(lineIndex);
            int offset = lineOffset + Math.max(0, Math.min(column - 1, lineLength));
            viewer.setSelectedRange(offset, 0);
            viewer.revealRange(offset, 0);
        } catch (BadLocationException ignored) {
            // the position is outside the text; leave the caret where it is
        }
        viewer.getTextWidget().setFocus();
    }

    void setFocus() {
        viewer.getTextWidget().setFocus();
    }

    void dispose() {
        colors.dispose();
    }

    private static boolean isNameStart(char c) {
        return Character.isLetter(c) || c == '_' || c == ':';
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == ':' || c == '-' || c == '.';
    }

    /** Wires the partitions, the highlighting, the undo manager and the line numbers into the viewer. */
    private final class Configuration extends SourceViewerConfiguration {

        @Override
        public String[] getConfiguredContentTypes(ISourceViewer sourceViewer) {
            return CONTENT_TYPES.clone();
        }

        @Override
        public String getConfiguredDocumentPartitioning(ISourceViewer sourceViewer) {
            return PARTITIONING;
        }

        @Override
        public IUndoManager getUndoManager(ISourceViewer sourceViewer) {
            return undoManager;
        }

        @Override
        public PresentationReconciler getPresentationReconciler(ISourceViewer sourceViewer) {
            PresentationReconciler reconciler = new PresentationReconciler();
            reconciler.setDocumentPartitioning(PARTITIONING);
            DefaultDamagerRepairer markup = new DefaultDamagerRepairer(new XmlTagScanner(palette));
            reconciler.setDamager(markup, TAG);
            reconciler.setRepairer(markup, TAG);
            DefaultDamagerRepairer comment = new DefaultDamagerRepairer(
                    new WholePartitionScanner(new Token(new TextAttribute(palette.comment()))));
            reconciler.setDamager(comment, COMMENT);
            reconciler.setRepairer(comment, COMMENT);
            DefaultDamagerRepairer cdata = new DefaultDamagerRepairer(
                    new WholePartitionScanner(new Token(new TextAttribute(palette.cdata()))));
            reconciler.setDamager(cdata, CDATA);
            reconciler.setRepairer(cdata, CDATA);
            return reconciler;
        }
    }

    /** Returns one token for the whole partition (comments and CDATA sections). */
    private static final class WholePartitionScanner implements ITokenScanner {
        private final IToken token;
        private int start;
        private int length;
        private boolean returned;

        WholePartitionScanner(IToken token) {
            this.token = token;
        }

        @Override
        public void setRange(IDocument document, int offset, int rangeLength) {
            this.start = offset;
            this.length = rangeLength;
            this.returned = rangeLength <= 0;
        }

        @Override
        public IToken nextToken() {
            if (returned) {
                return Token.EOF;
            }
            returned = true;
            return token;
        }

        @Override
        public int getTokenOffset() {
            return start;
        }

        @Override
        public int getTokenLength() {
            return length;
        }
    }

    /**
     * Colours the inside of a tag partition such as {@code <name attr="value">}. The partition text is split into
     * segments in {@link #setRange}: tag names, attribute names, quoted values, and plain text for the rest.
     */
    private static final class XmlTagScanner implements ITokenScanner {
        private final IToken tagToken;
        private final IToken attributeToken;
        private final IToken valueToken;
        private final List<Segment> segments = new ArrayList<>();
        private int next;
        private Segment current;

        private record Segment(int offset, int length, IToken token) {
        }

        XmlTagScanner(Palette palette) {
            this.tagToken = new Token(new TextAttribute(palette.tagName()));
            this.attributeToken = new Token(new TextAttribute(palette.attributeName()));
            this.valueToken = new Token(new TextAttribute(palette.attributeValue()));
        }

        @Override
        public void setRange(IDocument document, int offset, int length) {
            segments.clear();
            next = 0;
            current = null;
            try {
                tokenize(document.get(offset, length), offset);
            } catch (BadLocationException ignored) {
                // the range always lies inside the document; without segments the text keeps the default colour
            }
        }

        private void tokenize(String text, int base) {
            int n = text.length();
            int i = 0;
            int plainFrom = 0;
            boolean afterOpen = false;
            while (i < n) {
                char c = text.charAt(i);
                if (c == '"' || c == '\'') {
                    int close = text.indexOf(c, i + 1);
                    int end = close < 0 ? n : close + 1;
                    addPlain(plainFrom, i, base);
                    segments.add(new Segment(base + i, end - i, valueToken));
                    i = end;
                    plainFrom = i;
                    afterOpen = false;
                } else if (c == '<') {
                    afterOpen = true;
                    i++;
                } else if (isNameStart(c)) {
                    int end = i + 1;
                    while (end < n && isNameChar(text.charAt(end))) {
                        end++;
                    }
                    addPlain(plainFrom, i, base);
                    segments.add(new Segment(base + i, end - i, afterOpen ? tagToken : attributeToken));
                    i = end;
                    plainFrom = i;
                    afterOpen = false;
                } else {
                    // '/', '?' and '!' keep the name that follows them a tag name; anything else ends that state
                    if (c != '/' && c != '?' && c != '!') {
                        afterOpen = false;
                    }
                    i++;
                }
            }
            addPlain(plainFrom, n, base);
        }

        private void addPlain(int from, int to, int base) {
            if (to > from) {
                segments.add(new Segment(base + from, to - from, Token.UNDEFINED));
            }
        }

        @Override
        public IToken nextToken() {
            if (next >= segments.size()) {
                current = null;
                return Token.EOF;
            }
            current = segments.get(next++);
            return current.token();
        }

        @Override
        public int getTokenOffset() {
            return current == null ? 0 : current.offset();
        }

        @Override
        public int getTokenLength() {
            return current == null ? 0 : current.length();
        }
    }
}
