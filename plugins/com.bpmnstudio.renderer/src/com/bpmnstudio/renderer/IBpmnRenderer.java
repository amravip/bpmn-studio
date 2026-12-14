package com.bpmnstudio.renderer;

import java.util.List;
import java.util.function.Consumer;

import org.eclipse.swt.widgets.Composite;

import com.bpmnstudio.core.validation.ValidationIssue;

/**
 * Renderer-agnostic diagram canvas contract decoupling core &amp; UI from bpmn-js (Section 7.1, ADR-001).
 */
public interface IBpmnRenderer {

    interface Listener {
        void onRendererReady();

        void onSelectionChanged(List<SelectedElement> selection);

        void onDiagramXmlChanged(String rendererXml);

        void onRendererError(String message);

        default void onCustomTaskCreated(String elementId) {
        }

        /**
         * A custom task was created on the canvas. {@code paletteEntryId} is the id of the palette entry it was
         * started from, or null when it came from {@link IBpmnRenderer#addCustomTask(String, String, int, int)}.
         * Defaults to {@link #onCustomTaskCreated(String)} so existing listeners keep working.
         */
        default void onCustomTaskCreated(String elementId, String paletteEntryId) {
            onCustomTaskCreated(elementId);
        }

        /** Ctrl/Cmd+Z inside the canvas; the host undoes its command stack instead of bpmn-js's own. */
        default void onUndoRequested() {
        }

        /** Ctrl/Cmd+Y or Ctrl/Cmd+Shift+Z inside the canvas. */
        default void onRedoRequested() {
        }
    }

    record SelectedElement(String id, String type, String name) {
    }

    void createControl(Composite parent, Listener listener);

    void loadXml(String xml);

    /**
     * Loads XML into the canvas. With {@code keepViewport} the current zoom, scroll position and selection
     * are restored after the reload when a diagram was already shown; otherwise the canvas is fitted.
     */
    default void loadXml(String xml, boolean keepViewport) {
        loadXml(xml);
    }

    void selectElement(String elementId);

    void setValidationMarkers(List<ValidationIssue> issues);

    void setReadOnly(boolean readOnly, String reason);

    void setDarkTheme(boolean dark);

    /** Shows or hides the background grid. The grid is visible by default; the state survives the ready handshake. */
    default void setGridVisible(boolean visible) {
    }

    void zoom(String action);

    void undo();

    void redo();

    void addCustomTask(String bpmnLocalName, String label);

    /**
     * Starts a custom task at the given diagram coordinates (the centre of the new shape), so the host can choose a
     * free spot. Defaults to {@link #addCustomTask(String, String)} for renderers that cannot place shapes.
     */
    default void addCustomTask(String bpmnLocalName, String label, int centreX, int centreY) {
        addCustomTask(bpmnLocalName, label);
    }

    /** One entry of the custom task palette group (runtime palette entries of the project). */
    record PaletteEntry(String id, String group, String label, String bpmnLocalName) {
    }

    /**
     * Replaces the custom task palette group. Entries are shown after the standard palette tools; choosing one starts
     * a create tool for its element type, and {@link Listener#onCustomTaskCreated(String, String)} reports the result.
     * The renderer keeps the list and applies it again after the canvas reloads.
     */
    default void setPaletteEntries(List<PaletteEntry> entries) {
    }

    /**
     * Asynchronously exports the diagram as SVG. The renderer produces the file content (bpmn-js saveSVG, without
     * the background grid, in light colours), sanitizes it and passes it to {@code onSvgReady} on the UI thread.
     * Failures are reported through {@link Listener#onRendererError(String)} and the callback is not invoked.
     */
    void requestSvgExport(Consumer<String> onSvgReady);

    void requestPngExport(Consumer<byte[]> onPngReady);

    void dispose();
}
