package com.bpmnstudio.cli;

import java.io.PrintStream;
import java.util.Comparator;
import java.util.List;

import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/** Builds the runtime registry from the runtimes declared in plugin.xml files on the classpath. */
final class RuntimeCatalog {

    private RuntimeCatalog() {
    }

    /**
     * Returns a registry holding the Generic runtime plus every target runtime that could be
     * instantiated. A runtime that fails to load is reported on {@code err} and skipped.
     */
    static RuntimeRegistry createRegistry(PrintStream err) {
        RuntimeRegistry registry = new RuntimeRegistry();
        ClassLoader loader = RuntimeCatalog.class.getClassLoader();
        for (String className : PluginXmlScanner.findRuntimeClassNames(loader, err)) {
            try {
                Object instance = Class.forName(className, true, loader).getDeclaredConstructor().newInstance();
                if (instance instanceof ITargetRuntime runtime) {
                    registry.register(runtime);
                } else {
                    err.println("warning: " + className + " does not implement ITargetRuntime; skipped");
                }
            } catch (Throwable t) {
                err.println("warning: target runtime " + className + " failed to load: " + t);
            }
        }
        return registry;
    }

    /** Prints {@code id<TAB>name} for every available runtime, sorted by id. */
    static void printRuntimes(RuntimeRegistry registry, PrintStream out) {
        List<ITargetRuntime> runtimes = registry.getAllRuntimes().stream()
                .sorted(Comparator.comparing(ITargetRuntime::getId))
                .toList();
        for (ITargetRuntime runtime : runtimes) {
            out.println(runtime.getId() + "\t" + runtime.getName());
        }
    }
}
