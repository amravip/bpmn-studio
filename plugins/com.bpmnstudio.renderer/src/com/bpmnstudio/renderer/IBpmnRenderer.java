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
     * Asynchronously exports the diagram as SVG. The renderer produces the file content (bpmn-js saveSVG, without
     * the background grid, in light colours), sanitizes it and passes it to {@code onSvgReady} on the UI thread.
     * Failures are reported through {@link Listener#onRendererError(String)} and the callback is not invoked.
     */
    void requestSvgExport(Consumer<String> onSvgReady);

    void requestPngExport(Consumer<byte[]> onPngReady);

    void dispose();
}
