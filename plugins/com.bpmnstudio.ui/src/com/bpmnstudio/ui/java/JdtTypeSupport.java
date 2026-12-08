package com.bpmnstudio.ui.java;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IPackageFragmentRoot;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.ITypeHierarchy;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.core.search.IJavaSearchScope;
import org.eclipse.jdt.core.search.SearchEngine;
import org.eclipse.jdt.ui.IJavaElementSearchConstants;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jdt.ui.wizards.NewClassWizardPage;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PartInitException;

/** JDT-backed type support. Loaded only when {@code org.eclipse.jdt.ui} is installed. */
final class JdtTypeSupport implements JavaTypeSupport {

    @Override
    public boolean isAvailable(IProject project) {
        return true;
    }

    @Override
    public boolean hasJavaProject(IProject project) {
        return javaProject(project) != null;
    }

    @Override
    public String browse(Shell shell, IProject project, List<String> supertypes, String initial) {
        IJavaSearchScope scope = scopeFor(javaProject(project), supertypes);
        try {
            var dialog = JavaUI.createTypeDialog(shell, new ProgressMonitorDialog(shell), scope,
                    IJavaElementSearchConstants.CONSIDER_CLASSES, false, initial == null ? "" : initial);
            dialog.setTitle(supertypes.isEmpty() ? "Select Class"
                    : "Select " + simpleName(supertypes.get(0)) + " Class");
            dialog.setMessage(supertypes.isEmpty() ? "Choose a class:"
                    : "Choose a class implementing " + supertypes.get(0) + ":");
            if (dialog.open() != Window.OK) {
                return null;
            }
            Object[] results = dialog.getResult();
            return results != null && results.length > 0 && results[0] instanceof IType type
                    ? type.getFullyQualifiedName('.') : null;
        } catch (JavaModelException e) {
            return null;
        }
    }

    @Override
    public boolean open(IProject project, String fqn) {
        IType type = findType(javaProject(project), fqn);
        if (type == null) {
            return false;
        }
        try {
            JavaUI.openInEditor(type);
            return true;
        } catch (PartInitException | JavaModelException e) {
            return false;
        }
    }

    @Override
    public boolean exists(IProject project, String fqn) {
        return findType(javaProject(project), fqn) != null;
    }

    @Override
    public String createClass(Shell shell, IProject project, List<String> supertypes, String suggestedName,
                              String suggestedPackage) {
        IJavaProject jp = javaProject(project);
        IPackageFragmentRoot root = firstSourceRoot(jp);
        if (root == null) {
            return null;
        }
        NewClassWizardPage page = new NewClassWizardPage();
        page.setPackageFragmentRoot(root, true);
        page.setPackageFragment(root.getPackageFragment(suggestedPackage == null ? "" : suggestedPackage), true);
        page.setTypeName(suggestedName, true);
        page.setSuperInterfaces(supertypes, true);
        page.setMethodStubSelection(false, false, true, true);

        Wizard wizard = new Wizard() {
            @Override
            public void addPages() {
                addPage(page);
            }

            @Override
            public boolean performFinish() {
                try {
                    getContainer().run(true, true, monitor -> {
                        try {
                            page.createType(monitor);
                        } catch (CoreException e) {
                            throw new InvocationTargetException(e);
                        }
                    });
                    return true;
                } catch (InvocationTargetException | InterruptedException e) {
                    return false;
                }
            }
        };
        wizard.setWindowTitle("New Java Class");
        wizard.setNeedsProgressMonitor(true);
        if (new WizardDialog(shell, wizard).open() != org.eclipse.jface.window.Window.OK) {
            return null;
        }
        IType created = page.getCreatedType();
        if (created == null) {
            return null;
        }
        try {
            JavaUI.openInEditor(created);
        } catch (PartInitException | JavaModelException e) {
            // The class exists; failing to open it in the editor does not undo the creation.
        }
        return created.getFullyQualifiedName('.');
    }

    @Override
    public ClassCheck check(IProject project, String fqn, List<String> supertypes) {
        IJavaProject jp = javaProject(project);
        if (jp == null || fqn == null || fqn.isBlank()) {
            return ClassCheck.UNKNOWN;
        }
        IType type = findType(jp, fqn.trim().replace('$', '.'));
        if (type == null) {
            return ClassCheck.NOT_FOUND;
        }
        List<IType> required = supertypes.stream().map(st -> findType(jp, st)).filter(t -> t != null).toList();
        if (required.isEmpty()) {
            return ClassCheck.OK; // the engine API is not on the build path; nothing more to check
        }
        try {
            ITypeHierarchy hierarchy = type.newSupertypeHierarchy(null);
            for (IType st : required) {
                if (st.equals(type) || hierarchy.contains(st)) {
                    return ClassCheck.OK;
                }
            }
            return ClassCheck.WRONG_SUPERTYPE;
        } catch (JavaModelException e) {
            return ClassCheck.UNKNOWN;
        }
    }

    private static IJavaProject javaProject(IProject project) {
        if (project == null || !project.isOpen()) {
            return null;
        }
        try {
            return project.hasNature(JavaCore.NATURE_ID) ? JavaCore.create(project) : null;
        } catch (CoreException e) {
            return null;
        }
    }

    private static IType findType(IJavaProject jp, String fqn) {
        if (jp == null || fqn == null || fqn.isBlank()) {
            return null;
        }
        try {
            return jp.findType(fqn);
        } catch (JavaModelException e) {
            return null;
        }
    }

    /** Hierarchy of the first supertype that resolves, else the Java project, else the workspace. */
    private static IJavaSearchScope scopeFor(IJavaProject jp, List<String> supertypes) {
        if (jp == null) {
            return SearchEngine.createWorkspaceScope();
        }
        try {
            for (String supertype : supertypes) {
                IType type = jp.findType(supertype);
                if (type != null) {
                    return SearchEngine.createHierarchyScope(type);
                }
            }
            return SearchEngine.createJavaSearchScope(new IJavaElement[] { jp }, true);
        } catch (JavaModelException e) {
            return SearchEngine.createWorkspaceScope();
        }
    }

    private static IPackageFragmentRoot firstSourceRoot(IJavaProject jp) {
        if (jp == null) {
            return null;
        }
        try {
            for (IPackageFragmentRoot root : jp.getPackageFragmentRoots()) {
                if (root.getKind() == IPackageFragmentRoot.K_SOURCE) {
                    return root;
                }
            }
        } catch (JavaModelException e) {
            return null;
        }
        return null;
    }

    private static String simpleName(String fqn) {
        return fqn.substring(fqn.lastIndexOf('.') + 1);
    }
}
