package com.bpmnstudio.ui.java;

import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.swt.widgets.Shell;

/**
 * Java type browsing and class creation for class-valued properties. The implementation is only loaded when the
 * Java development tools are installed (see {@link JavaTypeSupports}); the editor works without it.
 */
public interface JavaTypeSupport {

    /** True when browsing types works for this project (null means the workspace). */
    boolean isAvailable(IProject project);

    /** True when the project is an open Java project, so classes can be opened and created. */
    boolean hasJavaProject(IProject project);

    /**
     * Shows a type picker. Types are limited to the hierarchy of the first supertype found in the project's
     * classpath, else to the Java project, else to the workspace.
     *
     * @return the fully qualified name of the chosen type, or null when cancelled
     */
    String browse(Shell shell, IProject project, List<String> supertypes, String initial);

    /** Opens the type in the Java editor. Returns false when the type does not resolve. */
    boolean open(IProject project, String fqn);

    /**
     * Runs the New Class wizard with the given superinterfaces and method stubs for {@code execute} and
     * {@code notify}.
     *
     * @return the fully qualified name of the new type, or null when cancelled
     */
    String createClass(Shell shell, IProject project, List<String> supertypes, String suggestedName,
                       String suggestedPackage);

    /** True when the type resolves in the project's Java classpath. */
    boolean exists(IProject project, String fqn);
}
