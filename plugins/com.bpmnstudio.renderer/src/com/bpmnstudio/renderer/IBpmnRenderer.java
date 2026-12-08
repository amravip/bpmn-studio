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
    }

    record SelectedElement(String id, String type, String name) {
    }

    void createControl(Composite parent, Listener listener);

    void loadXml(String xml);

    void selectElement(String elementId);

    void setValidationMarkers(List<ValidationIssue> issues);

    void setReadOnly(boolean readOnly, String reason);

    void setDarkTheme(boolean dark);

    void zoom(String action);

    void undo();

    void redo();

    void addCustomTask(String bpmnLocalName, String label);

    String exportSanitizedSvg();

    void requestPngExport(Consumer<byte[]> onPngReady);

    void dispose();
}
