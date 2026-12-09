# com.bpmnstudio.ui

The Eclipse integration of BPMN Studio. It provides the multi-page BPMN editor, the properties panel, the outline, problem markers and quick fixes, batch validation, the preferences and project property pages, the new diagram wizard and the validate command.

## Key entry points

- `BpmnStudioEditor` ([`src/com/bpmnstudio/ui/editor/BpmnStudioEditor.java`](src/com/bpmnstudio/ui/editor/BpmnStudioEditor.java)): owns the `BpmnDocument` and the `CommandStack`, and drives the renderer.
- `PropertiesPanel` and `RowEditDialog` ([`src/com/bpmnstudio/ui/editor/`](src/com/bpmnstudio/ui/editor/)): the property sections and table editing.
- `BpmnMarkerManager` and `BpmnBatchValidationJob` ([`src/com/bpmnstudio/ui/markers/`](src/com/bpmnstudio/ui/markers/)): markers and workspace validation.
- `NewBpmnDiagramWizard` ([`src/com/bpmnstudio/ui/wizard/`](src/com/bpmnstudio/ui/wizard/)): the new diagram wizard.
- The contributions are declared in [`plugin.xml`](plugin.xml).

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). This bundle has no test sources. Model behavior is tested in `tests/com.bpmnstudio.tests`. For UI changes, follow [UX-GUIDELINES.md](../../docs/UX-GUIDELINES.md) and the visual QA procedure in [releng/qa/README.md](../../releng/qa/README.md).

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudioui) for the extension points used and the dependencies. The threading model is described in [architecture.md](../../docs/developer/architecture.md#threading).
