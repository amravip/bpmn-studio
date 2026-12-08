package com.bpmnstudio.ui.editor;

import org.eclipse.jface.resource.ResourceManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;

import com.bpmnstudio.ui.BpmnImages;

/**
 * Compact validation status on the toolbar row: error and warning counts with their icons, or a green check
 * and "No problems" when the document is clean. Clicking it runs the supplied action (the editor opens the
 * Problems view). The text and icons carry the state, so the colour is never the only signal.
 */
final class ValidationSummary {

    private final Composite panel;
    private final Label errorIcon;
    private final Label errorCount;
    private final Label warningIcon;
    private final Label warningCount;
    private final Label validIcon;
    private final Label validText;

    ValidationSummary(Composite parent, ResourceManager images, Runnable openProblems) {
        panel = new Composite(parent, SWT.NONE);
        GridLayout layout = new GridLayout(6, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        layout.horizontalSpacing = 4;
        panel.setLayout(layout);
        panel.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

        Image error = PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJS_ERROR_TSK);
        Image warning = PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJS_WARN_TSK);
        errorIcon = icon(error);
        errorCount = text();
        warningIcon = icon(warning);
        warningCount = text();
        validIcon = icon(images.createImage(BpmnImages.toolbar("valid")));
        validText = text();
        validText.setText("No problems");

        Runnable click = openProblems;
        MouseAdapter open = new MouseAdapter() {
            @Override
            public void mouseUp(MouseEvent e) {
                click.run();
            }
        };
        for (Control c : new Control[] {panel, errorIcon, errorCount, warningIcon, warningCount, validIcon, validText}) {
            c.addMouseListener(open);
        }
        update(0, 0);
    }

    /** Updates the counts, the visibility of each group, and the tooltip. */
    void update(int errors, int warnings) {
        show(errorIcon, errors > 0);
        show(errorCount, errors > 0);
        show(warningIcon, warnings > 0);
        show(warningCount, warnings > 0);
        boolean clean = errors == 0 && warnings == 0;
        show(validIcon, clean);
        show(validText, clean);
        errorCount.setText(String.valueOf(errors));
        warningCount.setText(String.valueOf(warnings));
        String tip = tooltip(errors, warnings);
        panel.setToolTipText(tip);
        for (Control c : new Control[] {errorIcon, errorCount, warningIcon, warningCount, validIcon, validText}) {
            c.setToolTipText(tip);
        }
        panel.getShell().layout(true, true);
    }

    /** "3 errors, 1 warning — click to open the Problems view", or "No problems". */
    static String tooltip(int errors, int warnings) {
        if (errors == 0 && warnings == 0) {
            return "No problems";
        }
        StringBuilder sb = new StringBuilder();
        if (errors > 0) {
            sb.append(errors).append(errors == 1 ? " error" : " errors");
        }
        if (warnings > 0) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(warnings).append(warnings == 1 ? " warning" : " warnings");
        }
        return sb.append(" — click to open the Problems view").toString();
    }

    private Label icon(Image image) {
        Label label = new Label(panel, SWT.NONE);
        label.setImage(image);
        label.setLayoutData(new GridData(SWT.CENTER, SWT.CENTER, false, false));
        return label;
    }

    private Label text() {
        Label label = new Label(panel, SWT.NONE);
        label.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        return label;
    }

    private static void show(Control control, boolean visible) {
        control.setVisible(visible);
        ((GridData) control.getLayoutData()).exclude = !visible;
    }
}
