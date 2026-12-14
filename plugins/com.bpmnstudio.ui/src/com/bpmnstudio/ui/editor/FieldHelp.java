package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.preference.JFacePreferences;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/**
 * Field help: the info icon after a field label, the Ctrl+F1 key, and the popup that shows a field's help text.
 *
 * <p>The help text is the {@code tooltip} of the field. Text between backticks is shown in the text font, so an
 * example such as {@code `${initiator}`} stands out. The popup is a borderless tool shell anchored below its control.
 * It closes on Esc and when it loses activation (a click elsewhere). Esc returns the focus to the control that opened
 * it; a click elsewhere leaves the focus where the user put it. Colors come from the JFace information colors, so the
 * popup follows the light and dark themes.
 */
final class FieldHelp {

    /** Width of the help text in pixels, before any wrapping. */
    private static final int TEXT_WIDTH = 360;
    private static final String NO_HELP = "No help is available for this field.";

    private static Shell openShell;
    private static Control returnFocus;

    private FieldHelp() {
    }

    /** The info image of the platform's field decorations: a small, crisp "i" that follows the theme. */
    static Image infoImage() {
        return FieldDecorationRegistry.getDefault()
                .getFieldDecoration(FieldDecorationRegistry.DEC_INFORMATION).getImage();
    }

    /** Width reserved after a label for the info icon, including the gap. */
    static int iconSpace() {
        return infoImage().getBounds().width + 6;
    }

    /**
     * An info icon for the field. A click opens the help popup. The icon has the field's help as its hover tooltip and
     * an accessible name ("Help for Due date").
     */
    static Label icon(Composite parent, String fieldName, String help) {
        Label icon = new Label(parent, SWT.NONE);
        icon.setImage(infoImage());
        icon.setToolTipText(text(help));
        icon.setCursor(parent.getDisplay().getSystemCursor(SWT.CURSOR_HAND));
        icon.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        icon.getAccessible().addAccessibleListener(new AccessibleAdapter() {
            @Override
            public void getName(AccessibleEvent e) {
                e.result = "Help for " + fieldName;
            }
        });
        icon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseDown(MouseEvent e) {
                if (e.button == 1) {
                    open(icon, null, fieldName, help);
                }
            }
        });
        return icon;
    }

    /** Ctrl+F1 on the control opens the help popup of its field. */
    static void attach(Control control, String fieldName, String help) {
        control.addListener(SWT.KeyDown, ev -> {
            if (ev.keyCode == SWT.F1 && (ev.stateMask & SWT.CTRL) != 0) {
                ev.doit = false;
                open(control, control, fieldName, help);
            }
        });
    }

    /** Closes the open help popup, if any, without moving the focus. */
    static void close() {
        dispose(false);
    }

    /**
     * Opens the help popup below the anchor. {@code focusReturn} receives the focus when the popup closes with Esc;
     * it may be null.
     */
    static void open(Control anchor, Control focusReturn, String fieldName, String help) {
        if (anchor == null || anchor.isDisposed()) {
            return;
        }
        dispose(false);
        Display display = anchor.getDisplay();
        Color bg = color(JFacePreferences.INFORMATION_BACKGROUND_COLOR,
                display.getSystemColor(SWT.COLOR_INFO_BACKGROUND));
        Color fg = color(JFacePreferences.INFORMATION_FOREGROUND_COLOR,
                display.getSystemColor(SWT.COLOR_INFO_FOREGROUND));

        Shell shell = new Shell(anchor.getShell(), SWT.TOOL | SWT.NO_TRIM | SWT.ON_TOP);
        shell.setLayout(new FillLayout());
        Composite panel = new Composite(shell, SWT.BORDER);
        panel.setBackground(bg);
        GridLayout layout = new GridLayout(1, false);
        layout.marginWidth = 10;
        layout.marginHeight = 8;
        layout.verticalSpacing = 6;
        panel.setLayout(layout);

        Label title = new Label(panel, SWT.WRAP);
        title.setText(fieldName == null ? "" : fieldName);
        title.setFont(JFaceResources.getFontRegistry().getBold(JFaceResources.DIALOG_FONT));
        title.setBackground(bg);
        title.setForeground(fg);
        title.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

        StyledText body = new StyledText(panel, SWT.READ_ONLY | SWT.WRAP);
        body.setEditable(false);
        body.setBackground(bg);
        body.setForeground(fg);
        setHelpText(body, text(help), fg);
        Point size = body.computeSize(TEXT_WIDTH, SWT.DEFAULT);
        GridData bodyData = new GridData(SWT.FILL, SWT.TOP, true, false);
        bodyData.widthHint = TEXT_WIDTH;
        bodyData.heightHint = size.y;
        body.setLayoutData(bodyData);

        returnFocus = focusReturn;
        KeyAdapter escape = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.keyCode == SWT.ESC) {
                    e.doit = false;
                    dispose(true);
                }
            }
        };
        body.addKeyListener(escape);
        shell.addKeyListener(escape);
        shell.addListener(SWT.Deactivate, ev -> display.asyncExec(() -> {
            if (openShell == shell) {
                dispose(false);
            }
        }));
        openShell = shell;

        shell.pack();
        place(shell, anchor);
        shell.open();
        body.setFocus();
    }

    /** Below the anchor, or above it when there is no room; kept inside the display's client area. */
    private static void place(Shell shell, Control anchor) {
        Display display = anchor.getDisplay();
        Rectangle area = display.getClientArea();
        Rectangle box = shell.getBounds();
        Point below = anchor.toDisplay(0, anchor.getSize().y + 2);
        int y = below.y;
        if (y + box.height > area.y + area.height) {
            y = anchor.toDisplay(0, 0).y - box.height - 2;
        }
        int x = Math.min(below.x, area.x + area.width - box.width);
        shell.setLocation(Math.max(area.x, x), Math.max(area.y, y));
    }

    private static void dispose(boolean restoreFocus) {
        Shell shell = openShell;
        Control back = returnFocus;
        openShell = null;
        returnFocus = null;
        if (shell != null && !shell.isDisposed()) {
            shell.dispose();
        }
        if (restoreFocus && back != null && !back.isDisposed()) {
            back.setFocus();
        }
    }

    /** Shows the text, with the text between backticks in the monospace text font. */
    static void setHelpText(StyledText body, String help, Color fg) {
        String[] parts = help.split("`", -1);
        StringBuilder plain = new StringBuilder();
        List<int[]> code = new ArrayList<>();
        for (int i = 0; i < parts.length; i++) {
            if (i % 2 == 1) {
                code.add(new int[] {plain.length(), parts[i].length()});
            }
            plain.append(parts[i]);
        }
        body.setText(plain.toString());
        Font mono = JFaceResources.getFont(JFaceResources.TEXT_FONT);
        for (int[] range : code) {
            if (range[1] > 0) {
                StyleRange style = new StyleRange(range[0], range[1], fg, null);
                style.font = mono;
                body.setStyleRange(style);
            }
        }
    }

    /** The help text, or a neutral sentence when a field has none. */
    static String text(String help) {
        return help == null || help.isBlank() ? NO_HELP : help;
    }

    private static Color color(String key, Color fallback) {
        Color c = JFaceResources.getColorRegistry().get(key);
        return c == null ? fallback : c;
    }
}
