package com.bpmnstudio.ui;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

import com.bpmnstudio.runtime.api.GenericBpmnRuntime;

public final class BpmnUiActivator extends AbstractUIPlugin {

    public static final String PLUGIN_ID = "com.bpmnstudio.ui";
    public static final String PREF_DEFAULT_RUNTIME_ID = "defaultTargetRuntimeId";
    /** Canvas colours: {@link #CANVAS_THEME_AUTO}, {@link #CANVAS_THEME_LIGHT} or {@link #CANVAS_THEME_DARK}. */
    public static final String PREF_CANVAS_THEME = "canvasTheme";
    public static final String CANVAS_THEME_AUTO = "auto";
    public static final String CANVAS_THEME_LIGHT = "light";
    public static final String CANVAS_THEME_DARK = "dark";
    /** Replaced by {@link #PREF_CANVAS_THEME}; read once so that an existing "dark" choice carries over. */
    public static final String PREF_DARK_CANVAS = "darkCanvasTheme";
    public static final String PREF_SHOW_GRID = "showCanvasGrid";

    private static BpmnUiActivator plugin;

    @Override
    public void start(BundleContext context) throws Exception {
        super.start(context);
        plugin = this;
        IPreferenceStore store = getPreferenceStore();
        store.setDefault(PREF_DEFAULT_RUNTIME_ID, GenericBpmnRuntime.ID);
        store.setDefault(PREF_CANVAS_THEME, CANVAS_THEME_AUTO);
        store.setDefault(PREF_DARK_CANVAS, false);
        store.setDefault(PREF_SHOW_GRID, true);
        if (store.getBoolean(PREF_DARK_CANVAS) && store.isDefault(PREF_CANVAS_THEME)) {
            store.setValue(PREF_CANVAS_THEME, CANVAS_THEME_DARK);
        }
        store.setToDefault(PREF_DARK_CANVAS);
    }

    @Override
    public void stop(BundleContext context) throws Exception {
        plugin = null;
        super.stop(context);
    }

    public static BpmnUiActivator getDefault() {
        return plugin;
    }
}
