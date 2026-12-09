# com.bpmnstudio.renderer

Hosts the diagram canvas: a bpmn-js editor, bundled offline, running in an SWT `Browser`. It implements the bridge between Java and JavaScript and enforces the navigation and Content Security Policy rules of the canvas.

## Key entry points

- `SwtBpmnJsRenderer` ([`src/com/bpmnstudio/renderer/SwtBpmnJsRenderer.java`](src/com/bpmnstudio/renderer/SwtBpmnJsRenderer.java)): creates the browser, calls `window.BpmnStudioHost` functions, and receives events through the `bpmnStudioBridge` function.
- `RendererSecurityPolicy` and `OfflineAssetManager` ([`src/com/bpmnstudio/renderer/`](src/com/bpmnstudio/renderer/)): the navigation allow list and the extraction of the canvas assets.
- [`frontend/`](frontend/): the Node project that builds the canvas. Its `src/index.js` defines the functions that Java calls.

## Build and test

The frontend must be built before Maven, because this bundle packages `web/dist/`:

```bash
npm --prefix frontend ci
npm --prefix frontend run build
```

Then build the reactor as described in [building.md](../../docs/developer/building.md). Tests are in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests), including `RendererOfflineAndPerformanceTest`.

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudiorenderer) for the frontend details. The bridge and the security model are described in [architecture.md](../../docs/developer/architecture.md#java-and-javascript-bridge).
