package com.bpmnstudio.ui.editor;

import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Shell;

import com.bpmnstudio.ui.java.JavaTypeSupport;

/** Browse, open and create actions for class-valued fields, shared by ClassField and the row dialog. */
final class ClassTypeActions {

    static final String NEEDS_JDT = "Install the Java development tools (JDT) to browse and create classes.";
    static final String NEEDS_JAVA_PROJECT = "Browsing and creating classes needs a Java project. Put the BPMN file"
            + " in a Java project to open or create classes.";

    private final JavaTypeSupport javaTypes;
    private final IProject project;

    ClassTypeActions(JavaTypeSupport javaTypes, IProject project) {
        this.javaTypes = javaTypes;
        this.project = project;
    }

    boolean canBrowse() {
        return javaTypes.isAvailable(project);
    }

    boolean canCreate() {
        return canBrowse() && javaTypes.hasJavaProject(project);
    }

    /** Tooltip for the Browse control: says why it is disabled, otherwise what it does. */
    String browseTooltip() {
        return canBrowse() ? "Pick a class from the Java projects in the workspace." : NEEDS_JDT;
    }

    String browse(Shell shell, List<String> supertypes, String current) {
        return javaTypes.browse(shell, project, supertypes, simpleName(current));
    }

    /** Opens a resolving class; reports when it cannot be opened. */
    void open(Shell shell, String fqn) {
        if (!javaTypes.open(project, fqn)) {
            MessageDialog.openInformation(shell, "Open Class", fqn + " could not be opened in the Java editor.");
        }
    }

    /** Runs the New Class wizard, prefilled from the current value when it names a class. */
    String create(Shell shell, List<String> supertypes, String suggestedName, String current) {
        String simple = simpleName(current);
        String pkg = packageOf(current);
        return javaTypes.createClass(shell, project, supertypes, simple.isBlank() ? suggestedName : simple,
                pkg.isBlank() ? null : pkg);
    }

    /** Explains why opening or creating is not possible, for the hyperlink. */
    void explainUnavailable(Shell shell) {
        MessageDialog.openInformation(shell, "Java Class", canBrowse() ? NEEDS_JAVA_PROJECT : NEEDS_JDT);
    }

    /** Suggested class name: the element name in UpperCamelCase plus Delegate or Listener from the supertype. */
    static String suggestName(String elementBase, List<String> supertypes) {
        StringBuilder stem = new StringBuilder();
        for (String part : elementBase.split("[^A-Za-z0-9]+")) {
            if (!part.isEmpty()) {
                stem.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            }
        }
        if (stem.isEmpty()) {
            stem.append("Element");
        }
        if (Character.isDigit(stem.charAt(0))) {
            stem.insert(0, '_');
        }
        String suffix = "";
        if (!supertypes.isEmpty()) {
            String first = simpleName(supertypes.get(0));
            if (first.endsWith("Delegate")) {
                suffix = "Delegate";
            } else if (first.endsWith("Listener")) {
                suffix = "Listener";
            }
        }
        if (!suffix.isEmpty() && !stem.toString().endsWith(suffix)) {
            stem.append(suffix);
        }
        return stem.toString();
    }

    static String simpleName(String fqn) {
        String v = fqn == null ? "" : fqn.trim();
        return v.substring(v.lastIndexOf('.') + 1);
    }

    static String packageOf(String fqn) {
        String v = fqn == null ? "" : fqn.trim();
        int dot = v.lastIndexOf('.');
        return dot < 0 ? "" : v.substring(0, dot);
    }
}
