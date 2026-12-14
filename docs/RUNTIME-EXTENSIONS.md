# Adding an engine runtime

A runtime adds engine-specific support to BPMN Studio: detection, properties, palette entries, custom tasks,
validation and quick fixes. Engine logic lives only in runtime bundles; the core stays engine-neutral.
`examples/com.bpmnstudio.runtime.sample` (`AcmeSampleRuntime`) is a complete, minimal example.

## Registering a runtime

Contribute one extension to `com.bpmnstudio.runtime.api.targetRuntime`:

```xml
<extension point="com.bpmnstudio.runtime.api.targetRuntime">
   <runtime id="com.acme.runtime" name="Acme Engine 1.x" class="com.acme.runtime.AcmeRuntime"/>
</extension>
```

The class implements `com.bpmnstudio.runtime.api.ITargetRuntime`. Only `getId`, `getName`,
`getEngineVersionRange` and `getDescription` are required; every other method has a default, so a runtime
implements only what it supports. Runtime ids must be unique: when two runtimes use the same id, the first
one registered is kept and the other is ignored with a warning.

## Reserved extension points

`com.bpmnstudio.runtime.api` also declares the extension points below. They are **reserved for future use**:
BPMN Studio does not read them yet, so contributions to them have no effect. Their ids are kept so they stay
available. Use the `ITargetRuntime` method instead.

| Reserved extension point | Use today |
|---|---|
| `modelExtension` | `getVendorNamespaces()` for namespaces; `getPropertySections(...)` for the attributes and nested elements you edit |
| `modelEnablement` | `getCapabilities(String bpmnElementLocalName)` |
| `paletteContribution` | `getPaletteEntries()` |
| `customTask` | `getCustomTasks()`, or `getCustomTasks(String resourceScope)` to limit the tasks to one project |
| `propertyProvider` | `getPropertySections(...)` (sections, tables, class fields); `getPropertyDescriptors(...)` for simple attributes |
| `diagramBehavior` | No equivalent yet |
| `validator` | `getValidators()` |
| `quickFix` | `getQuickFixes(ValidationIssue)` |
| `resourceResolver` | `onProjectResource(String path, String content)` for declarative project files, with `forgetProjectResource(String path)` and `forgetProjectResources(String resourceScope)` to drop them; `getClassReferences(...)` for Java classes named in the diagram |
| `importExport` | No equivalent yet |

If a reserved point is wired up in a later release, its schema will be documented then, and the
`ITargetRuntime` methods above will keep working.
