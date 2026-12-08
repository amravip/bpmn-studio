package com.bpmnstudio.ui;

import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

import com.bpmnstudio.runtime.api.GenericBpmnRuntime;

public final class BpmnUiActivator extends AbstractUIPlugin {

    public static final String PLUGIN_ID = "com.bpmnstudio.ui";
    public static final String PREF_DEFAULT_RUNTIME_ID = "defaultTargetRuntimeId";
    public static final String PREF_DARK_CANVAS = "darkCanvasTheme";
    public static final String PREF_SHOW_GRID = "showCanvasGrid";

    private static BpmnUiActivator plugin;

    @Override
    public void start(BundleContext context) throws Exception {
        super.start(context);
        plugin = this;
        getPreferenceStore().setDefault(PREF_DEFAULT_RUNTIME_ID, GenericBpmnRuntime.ID);
        getPreferenceStore().setDefault(PREF_DARK_CANVAS, false);
        getPreferenceStore().setDefault(PREF_SHOW_GRID, true);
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
