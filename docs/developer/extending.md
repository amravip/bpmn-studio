# Extending BPMN Studio with a runtime

This page is a short guide to writing an engine runtime, using the sample runtime in the repository as the worked example. The contract itself, including the full list of `ITargetRuntime` methods and the reserved extension points, is in [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md). The XML that the Activiti and Flowable profiles edit is described in [ENGINE-EXTENSIONS.md](../ENGINE-EXTENSIONS.md).

## What a runtime can do

A runtime adds engine support without changing the core bundles. It can:

- detect that a `.bpmn` file belongs to it (`detect`), and declare the vendor namespaces it uses (`getVendorNamespaces`);
- add sections, fields and tables to the properties panel (`getPropertySections`, `getPropertyDescriptors`);
- add custom tasks and palette entries (`getCustomTasks`, `getPaletteEntries`);
- add validation rules (`getValidators`) and quick fixes (`getQuickFixes`);
- list the Java classes that a diagram names (`getClassReferences`), so that the editor can check them against the build path.

A runtime that implements only `getId`, `getName`, `getEngineVersionRange` and `getDescription` is valid. Every other method has a default.

## Worked example: the Acme sample runtime

[`examples/com.bpmnstudio.runtime.sample`](../../examples/com.bpmnstudio.runtime.sample) is a complete runtime for a fictitious engine, "Acme Sample Engine 1.0". Its class is [`AcmeSampleRuntime`](../../examples/com.bpmnstudio.runtime.sample/src/com/bpmnstudio/runtime/sample/AcmeSampleRuntime.java).

Copy this bundle as the starting point for your own runtime, and follow the steps below.

### Step 1: Create the bundle

- **`META-INF/MANIFEST.MF`** must declare `Bundle-RequiredExecutionEnvironment: JavaSE-21` and require `com.bpmnstudio.core` and `com.bpmnstudio.runtime.api` at version `1.1.0`. Export your package.
- **`build.properties`** lists the parts that go into the bundle, following the sample: `bin.includes = META-INF/,.,plugin.xml`.
- **`pom.xml`** uses `<packaging>eclipse-plugin</packaging>`, as the sample's `pom.xml` does, and the root `pom.xml` must list the bundle as a module.

### Step 2: Implement `ITargetRuntime`

Implement the four required methods and the methods your engine needs. The sample uses these:

| Method | Sample behavior |
|---|---|
| `getId()` | `com.bpmnstudio.runtime.sample.acme`. Ids must be unique. |
| `getName()` | The display name shown in the runtime selector. |
| `getEngineVersionRange()` | `1.0.x` |
| `detect(BpmnDocument)` | Returns a confidence of 95 when the document declares the Acme namespace. |
| `getVendorNamespaces()` | Maps the prefix `acme` to `http://example.org/acme/bpmn/1.0`. |

Detection confidence decides the active runtime. The highest unambiguous score wins, and a tie falls back to Generic. Return `RuntimeDetectionResult.NONE` when the document does not belong to your engine.

### Step 3: Add properties

`getPropertySections(document, elementId)` returns `PropertySection` objects, built from `PropertyField` values. The sample adds a section named "Acme Wiring" to service tasks only. It contains:

- a `ClassField` for the handler class, stored in the `acme:handler` attribute;
- a `TableField` for the `acme:param` elements under `extensionElements`, with the columns name, value and kind.

Each edit returns an `ICommand` (for example `SetAttributeCommand`), so the change joins the undo stack. Return `null` from the setter when nothing changed. The sample's `setHandler` does this.

### Step 4: Add custom tasks, a palette entry and a validator

- `getCustomTasks()` returns `CustomTaskDescriptor` records. The sample declares "Acme Audit Checkpoint", a service task with the default attributes `acme:audit="true"` and `acme:auditLevel="HIGH"`.
- `getPaletteEntries()` returns `PaletteEntryDescriptor` records that point at a custom task by id.
- `getValidators()` returns `IBpmnValidator` objects. The sample's validator reports the rule id `acme.audit.missingLevel` when a task has `acme:audit="true"` and no `acme:auditLevel`.

Use a rule id prefix that identifies your runtime, such as `acme.`, so that users can tell the rules apart in the Problems view.

### Step 5: Register the runtime

Declare one extension to `com.bpmnstudio.runtime.api.targetRuntime` in `plugin.xml`:

```xml
<extension point="com.bpmnstudio.runtime.api.targetRuntime">
   <runtime id="com.acme.runtime" name="Acme Engine 1.x"
            class="com.acme.runtime.AcmeRuntime"/>
</extension>
```

The `class` attribute names your `ITargetRuntime` implementation. The sample's [`plugin.xml`](../../examples/com.bpmnstudio.runtime.sample/plugin.xml) is the same shape. Do not contribute to the reserved extension points, because BPMN Studio does not read them ([RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md#reserved-extension-points)).

### Step 6: Include the bundle in the build

- Add your bundle to the `<modules>` list in the root [`pom.xml`](../../pom.xml). The sample is listed there.
- To ship it, add a feature like [`features/com.bpmnstudio.feature.sdk`](../../features/com.bpmnstudio.feature.sdk), with `feature.xml` (the `<import>` of `com.bpmnstudio.feature.core` at version 1.1.0 and a `<plugin>` entry), and add the feature to `repository/category.xml`.
- The headless CLI reads only the runtimes whose artifacts are listed in `tools/bpmn-studio-cli/pom.xml`. To validate your diagrams in CI with your runtime, add your bundle there as well. See [components.md](components.md#toolsbpmn-studio-cli).

### Step 7: Test the runtime

The sample is tested in `RuntimeFrameworkAndProfilesTest`. The test `thirdPartyAcmeSampleRuntimeValidatesWithoutCoreChanges` does four things:

1. It parses a small BPMN document that uses the Acme namespace with `BpmnDocument.fromString`.
2. It checks that `RuntimeRegistry.resolve` selects the sample runtime.
3. It checks that the runtime contributes custom tasks and palette entries.
4. It runs `RuntimeRegistry.validateAll` and checks for the rule id `acme.audit.missingLevel`.

Write similar tests for your runtime in `tests/com.bpmnstudio.tests`, and add the runtime bundle to the `Require-Bundle` list and the surefire configuration of that module. Build and run the tests as described in [building.md](building.md).

## Rules to keep

- Keep engine logic in your bundle. The core bundles must not reference your engine.
- Read and write XML through `BpmnDocument` and the commands in `com.bpmnstudio.core`. Do not change the DOM directly, because the change would bypass undo and the preservation checks.
- Do not execute scripts, expressions or user classes while you model. Read them as data, as the jBPM `WidParser` does.
- Keep the namespace declarations of files you did not edit. `XmlPreservationMerger` depends on them.
