# Architecture

This page describes how BPMN Studio for Eclipse is structured: the module layers, the semantic model, the bridge between Java and the embedded canvas, XML preservation, security controls, runtime resolution, validation and threading. The per-module reference is in [components.md](components.md). The design decisions are recorded in the ADRs linked below, and this page does not repeat their reasoning.

## Module layers

Arrows point from a module to the modules it depends on (`Require-Bundle` in each `MANIFEST.MF`).

```mermaid
flowchart TD
    subgraph Eclipse workbench
        UI["com.bpmnstudio.ui<br/>editor, properties, markers, wizard"]
    end
    R["com.bpmnstudio.renderer<br/>SWT Browser + bundled bpmn-js"]
    API["com.bpmnstudio.runtime.api<br/>ITargetRuntime SPI, RuntimeRegistry"]
    CORE["com.bpmnstudio.core<br/>BpmnDocument, CommandStack, XML, validation"]
    FAM["com.bpmnstudio.runtime.activitifamily<br/>shared Activiti and Flowable support"]
    JBPM["com.bpmnstudio.runtime.jbpm"]
    ACT["com.bpmnstudio.runtime.activiti"]
    FLW["com.bpmnstudio.runtime.flowable"]
    SMP["examples/com.bpmnstudio.runtime.sample"]
    CLI["tools/bpmn-studio-cli<br/>plain Maven, outside the reactor"]

    UI --> CORE
    UI --> API
    UI --> R
    R --> CORE
    API --> CORE
    FAM --> API
    FAM --> CORE
    ACT --> FAM
    FLW --> FAM
    ACT --> API
    FLW --> API
    JBPM --> API
    JBPM --> CORE
    SMP --> API
    SMP --> CORE
    CLI -. "reuses core, api and runtime jars" .-> CORE
```

Rules that follow from the layering (see [CONTRIBUTING.md](../../CONTRIBUTING.md) and `AGENTS.md`):

- `core`, `renderer`, `ui` and `runtime.api` contain no engine-specific code.
- Engine knowledge lives only in runtime bundles, which depend on `runtime.api` and never on `ui`.
- `core` has no dependency on any other BPMN Studio bundle.

`com.bpmnstudio.runtime.api` depends on `core` because the SPI exposes core types such as `BpmnDocument`, `PropertySection` and `IBpmnValidator`.

## The single semantic model

`com.bpmnstudio.core` owns the BPMN document.

- `BpmnDocument` (`plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/model/BpmnDocument.java`) wraps a W3C DOM and keeps the original file bytes and charset. Load it with `BpmnDocument.load(byte[])` or `BpmnDocument.fromString(String)`. It also tracks a dirty flag and a read-only state for graphical editing.
- `CommandStack` (`.../core/command/CommandStack.java`) executes `ICommand` objects and provides undo and redo, grouped execution through `executeCompound`, and listeners for state changes.
- `ICommand` has three methods: `getLabel()`, `execute()` and `undo()`. Each user edit is one command, so it is one undo step.

Edits reach the model in three ways:

| Source of the change | Command or entry point |
|---|---|
| Properties panel fields and tables | `SetAttributeCommand`, `RenameIdCommand`, `SetFlowConditionCommand`, and the commands in `core.properties` such as `ElementEditCommand` and `DocumentEditCommand` |
| Diagram edits from bpmn-js | `ApplyGraphicalSyncCommand`, which calls `BpmnDocument.applyGraphicalXmlUpdate` and therefore `XmlPreservationMerger` |
| Whole-document changes (generate or repair diagram layout, edits in the XML Source page) | `SnapshotCommand`, which stores the XML before and after the change and restores it on undo |

Never mutate the DOM from UI code directly. A change made outside a command cannot be undone and bypasses the preservation checks.

## Java and JavaScript bridge

The diagram canvas is `bpmn-js` 17.11.1, built offline by esbuild into `plugins/com.bpmnstudio.renderer/web/dist/` (`frontend/build.mjs`). It runs in an SWT `Browser` created by `SwtBpmnJsRenderer`. The decision is recorded in [ADR-001](../ADR-001-renderer-decision.md).

**Java to JavaScript.** `SwtBpmnJsRenderer` calls `browser.execute("window.BpmnStudioHost.<function>(...)")`. String arguments are escaped with `toJsString`. The functions defined on `window.BpmnStudioHost` in `frontend/src/index.js` are:

| Function | Purpose |
|---|---|
| `importXml(xml, options)` | Load a document into the canvas |
| `exportSvg()`, `exportPng()` | Export the diagram; results come back as events |
| `zoom(action)` | Fit or zoom the viewport |
| `selectElement(id)` | Select an element |
| `setMarkers(markers)` | Show validation markers on elements |
| `setGridVisible(visible)`, `setTheme(theme)`, `setReadOnly(readOnly, reason)` | View settings |
| `undo()`, `redo()` | Undo and redo on the canvas |
| `addCustomTask(bpmnLocalName, label)` | Create a custom task from a runtime's palette |

**JavaScript to Java.** The page calls `window.bpmnStudioBridge(eventType, JSON payload)`. Java receives this through the SWT `BrowserFunction` named `bpmnStudioBridge`, which is created in `SwtBpmnJsRenderer`. `SwtBpmnJsRenderer.handleBridgeEvent` handles these event types: `ready`, `diagramChanged`, `selectionChanged`, `pngExported`, `svgExported`, `customTaskCreated`, `undoRequested`, `redoRequested` and `error`. The page also posts `imported`, which the Java side does not handle.

**Navigation.** A `LocationListener` consults `RendererSecurityPolicy`. It allows `about:blank` and `file:` URLs only when they resolve below the extracted asset directory. Everything else is cancelled.

**Assets.** `OfflineAssetManager` copies `index.html`, `bpmn-studio-canvas.js` and `bpmn-studio-canvas.css` from the bundle into a temporary directory and loads the page from there. If an asset is missing, the renderer shows a fallback message that points to the XML Source tab.

## Zero-loss XML

The aim is that a file which is opened and saved without changes is byte-identical, and that an edit changes only what the edit describes. The strategy is in [ADR-003](../ADR-003-xml-preservation-strategy.md). The mechanisms are:

- **Byte-identical save.** `BpmnDocument.toBytes()` returns a copy of the original bytes while the document is not dirty. When it is dirty, the DOM is serialized and then parsed again with `XmlSecurity` to confirm that the output is well-formed before it is returned.
- **Minimal-diff serialization.** `DomWriter` writes the DOM with formatting captured from the original bytes by `SourceFormatting`: attribute order, quote characters, start-tag layout, line endings and whitespace. Unchanged regions are not reformatted.
- **Merging canvas edits.** `XmlPreservationMerger.mergeGraphicalUpdate(originalDoc, updatedXml)` takes the XML exported by bpmn-js and reconciles it with the original DOM. Elements are matched by `id`. Unknown namespaces, extension elements, comments, CDATA sections and unrelated diagram data are kept. Root elements that bpmn-js does not author (such as `choreography`) are kept.
- **Read-only fallback.** If a file cannot be round-tripped safely, `BpmnDocument` sets a graphical read-only reason. The editor then keeps the XML Source page editable and blocks graphical saves with an explanation.

## Security controls

| Control | Where | Summary |
|---|---|---|
| Hardened parsing | `XmlSecurity` (`core.xml`) | DOCTYPE, external entities, external DTD and schema access are disabled. Secure processing is on. Defaults: 25 MiB input cap and 128 levels of nesting. |
| Sanitized SVG and escaped HTML | `XmlSecurity.sanitizeSvg`, `XmlSecurity.escapeHtml` | Applied to exported SVG and text inserted into HTML. |
| Offline canvas and CSP | `frontend/build.mjs` | The generated `index.html` declares `default-src 'none'`, with `self` scripts and styles (`unsafe-inline` for the bundled code), and `img-src` and `font-src` limited to `self` and `data:`. |
| Navigation restriction | `RendererSecurityPolicy` | Only `about:blank` and files below the asset root may load in the browser. |
| No execution of workspace content | `WidParser` in `runtime.jbpm` and all validators | Scripts, expressions, `.wid` handlers and user classes are read as data, never evaluated. |

Security regression tests live in `tests/com.bpmnstudio.tests` (`XmlSecurityAndPreservationTest`, `RendererOfflineAndPerformanceTest`, and the `qa` package, including `QaSecurityHardeningTest`).

## Runtime resolution

A runtime is an `ITargetRuntime` implementation that is contributed through the `com.bpmnstudio.runtime.api.targetRuntime` extension point. `RuntimeRegistry` (`runtime.api`) loads them from the Eclipse extension registry, or, in the headless CLI, from `plugin.xml` files. The full contract is in [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md).

`RuntimeRegistry.resolve(document, context)` chooses the active runtime in this order:

1. **File override.** An explicit runtime id for this file (`ResolutionSource.FILE_OVERRIDE`).
2. **Project setting** (`PROJECT_SETTING`).
3. **Workspace setting** (`WORKSPACE_SETTING`).
4. **Automatic detection** (`AUTO_DETECTED`). Each non-generic runtime's `detect(document)` returns a `RuntimeDetectionResult` with a confidence from 0 to 100. The highest unambiguous confidence wins. A tie produces the Generic runtime with a warning that asks the user to choose a profile.
5. **Generic fallback** (`GENERIC_FALLBACK`), `GenericBpmnRuntime`.

Failure isolation:

- An explicit id that is not installed or failed to load resolves to Generic, with a message that names the missing id.
- An exception thrown by one runtime's `detect` is logged and that runtime is skipped.
- Duplicate runtime ids keep the first registration and log a warning.
- A runtime's validator that throws is logged, and validation continues with the other validators.

## Validation pipeline

`RuntimeRegistry.validateAll(document, activeRuntime)` runs three layers in order and concatenates their `ValidationIssue` results:

1. `BpmnSchemaValidator` validates against the OMG BPMN 2.0.2 XSD files bundled in `plugins/com.bpmnstudio.core/schemas/`. No network access is used.
2. `CoreBpmnValidator` applies BPMN modeling rules that are independent of any engine.
3. The active runtime's `getValidators()` adds engine rules. Each validator runs isolated from the others.

Each `ValidationIssue` carries a rule id, a `ValidationSeverity`, a `ValidationCategory`, the element id and a message. Runtimes can also return `IQuickFix` objects from `getQuickFixes(issue)`. In the workbench, `BpmnMarkerManager` publishes the results as `problemMarker` markers, and `BpmnMarkerResolutionGenerator` offers the quick fixes. The CLI uses the same pipeline and reports the results in text, JSON or JUnit format.

## Threading

SWT widgets and the `Browser` are used only on the UI thread. Background work uses Eclipse jobs and returns to the UI thread through `Display.getDefault().asyncExec`.

| Work | Thread | Where |
|---|---|---|
| Renderer callbacks (`bpmnStudioBridge`) | UI thread, marshalled to the editor with `asyncExec` | `BpmnStudioEditor` |
| Commands on the document and undo and redo | UI thread | `BpmnStudioEditor`, `CommandStack` |
| Runtime resource scan on open | Job ("Discovering BPMN runtime resources") | `BpmnStudioEditor` |
| Checking Java classes named in the diagram (JDT) | Job, scheduled with a 150 ms delay | `BpmnStudioEditor` |
| Refreshing runtime project resources after workspace file changes (for example `.wid` files) | Job ("Updating BPMN runtime resources") | `BpmnStudioEditor` |
| Batch validation of workspace files | `BpmnBatchValidationJob` (a `Job`) | `plugins/com.bpmnstudio.ui/src/com/bpmnstudio/ui/markers/` |
| Selecting the active runtime | Synchronized method | `RuntimeRegistry.resolve` |

`BpmnDocument` has no internal synchronization. The editor mutates its document only on the UI thread. The batch validation job loads its own copy of each file (`BpmnDocument.load(bytes)`), so it does not share a document with an open editor.

## Related documents

- [ADR-001: Renderer decision](../ADR-001-renderer-decision.md)
- [ADR-002: Compatibility baseline](../ADR-002-compatibility-baseline.md)
- [ADR-003: XML preservation and security strategy](../ADR-003-xml-preservation-strategy.md)
- [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md) and [ENGINE-EXTENSIONS.md](../ENGINE-EXTENSIONS.md)
- [SPEC-VALIDATION.md](../SPEC-VALIDATION.md) and [BPMN-CONFORMANCE-MATRIX.md](../BPMN-CONFORMANCE-MATRIX.md)
- [components.md](components.md) for every module
