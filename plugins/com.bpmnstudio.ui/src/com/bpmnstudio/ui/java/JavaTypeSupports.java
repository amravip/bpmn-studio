package com.bpmnstudio.ui.java;

import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Platform;
import org.eclipse.swt.widgets.Shell;

/** Chooses the Java type support: the JDT implementation when the JDT UI bundle is installed, otherwise a no-op. */
public final class JavaTypeSupports {

    private static final String JDT_UI_BUNDLE = "org.eclipse.jdt.ui";

    private JavaTypeSupports() {
    }

    public static JavaTypeSupport create() {
        if (Platform.getBundle(JDT_UI_BUNDLE) != null) {
            return new JdtTypeSupport();
        }
        return Unavailable.INSTANCE;
    }

    /** Used when the Java development tools are not installed: browse and create are disabled. */
    private enum Unavailable implements JavaTypeSupport {
        INSTANCE;

        @Override
        public boolean isAvailable(IProject project) {
            return false;
        }

        @Override
        public boolean hasJavaProject(IProject project) {
            return false;
        }

        @Override
        public String browse(Shell shell, IProject project, List<String> supertypes, String initial) {
            return null;
        }

        @Override
        public boolean open(IProject project, String fqn) {
            return false;
        }

        @Override
        public String createClass(Shell shell, IProject project, List<String> supertypes, String suggestedName,
                                  String suggestedPackage) {
            return null;
        }

        @Override
        public boolean exists(IProject project, String fqn) {
            return false;
        }
    }
}
