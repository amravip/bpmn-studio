package com.bpmnstudio.engine.compat;

import org.junit.jupiter.api.Assumptions;

/**
 * Engine converter versions under test (set by the pom through surefire system properties) and the
 * version gates used to skip features an engine release does not model. A skip is always an explicit
 * assumption that names the version and the feature; nothing passes silently.
 */
final class Versions {

    static final String ACTIVITI = System.getProperty("activiti.version", "9.0.0");
    static final String FLOWABLE = System.getProperty("flowable.version", "8.0.0");

    private Versions() {
    }

    /** Numeric, dotted comparison: 5.22.0 is older than 6.0.0 and 9.0.0 is newer than 8.0.0. */
    static boolean atLeast(String actual, String minimum) {
        int[] a = parts(actual);
        int[] m = parts(minimum);
        for (int i = 0; i < Math.max(a.length, m.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < m.length ? m[i] : 0;
            if (x != y) {
                return x > y;
            }
        }
        return true;
    }

    private static int[] parts(String v) {
        String[] s = v.split("\\.");
        int[] out = new int[s.length];
        for (int i = 0; i < s.length; i++) {
            out[i] = Integer.parseInt(s[i].replaceAll("\\D.*", ""));
        }
        return out;
    }

    /** Skips (never passes) the calling test when the engine release is older than the feature's minimum. */
    static void assumeAtLeast(String engine, String actual, String minimum, String feature) {
        Assumptions.assumeTrue(atLeast(actual, minimum),
                () -> "SKIPPED " + engine + " " + actual + ": " + feature + " is not modelled before " + minimum);
    }

    /**
     * Calls a no-argument getter by name. Used only for getters that exist in some engine releases but not in the
     * release the harness compiles against; the caller gates the call with a version check first.
     */
    static Object call(Object bean, String getter) {
        try {
            return bean.getClass().getMethod(getter).invoke(bean);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(bean.getClass().getName() + " has no " + getter + "()", e);
        }
    }

    /**
     * Error code of an entry in {@code BpmnModel.getErrors()}: a plain String in the 5.x, 6.x and Flowable
     * converters, an {@code Error} object (read through getErrorCode) in Activiti 9.
     */
    static String errorCodeOf(Object entry) {
        return entry instanceof String s ? s : (String) call(entry, "getErrorCode");
    }

    /** Boolean form of {@link #call(Object, String)}. */
    static boolean flag(Object bean, String getter) {
        return Boolean.TRUE.equals(call(bean, getter));
    }

    /** Message prefix naming engine, version and element, used in every assertion. */
    static String at(String engine, String version, String elementId) {
        return engine + " " + version + " / " + elementId + ": ";
    }
}
