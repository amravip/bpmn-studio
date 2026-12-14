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

## Help text and expressions

Every field your runtime declares needs help. The help is the field's `tooltip` (or the descriptor's
description). It is shown as the hover tooltip of the field label and by Ctrl+F1, so write it for someone who has
not read the engine manual. The generated field reference (`docs/user-guide/fields/`) covers the built-in
profiles only, not third-party runtimes:

- At least 40 characters. `PropertyFieldHelpTest` checks every field of every registered runtime.
- Say what the field does and, where it matters, what happens when it is blank.
- Show examples in backticks, for example `` `${orderService.approve(execution)}` ``. Backtick spans
  are rendered in a monospace font.
- An expression field ends with an `Example:` line. Mark it with `TextHints.expression(lines, feedback)`.

Two optional methods on `ITargetRuntime` feed the expression editor and the condition language field.
Both default to an empty list, so a runtime that does not override them works unchanged.

```java
@Override
public List<ExpressionVariable> getExpressionVariables(BpmnDocument document, String elementId) {
    // Variables that expressions on this element can read, grouped by source.
    return List.of(new ExpressionVariable("kcontext", "Built-in", "The engine context.", "Engine"));
}

@Override
public List<String> getConditionLanguages() {
    // Suggested values for the "Condition language" field of sequence flows.
    return List.of("http://www.mvel.org/2.0", "http://www.java.com/java");
}
```

`ExpressionVariable(name, type, description, source)` is in `com.bpmnstudio.core.properties`. The source
groups the variables in the expression editor. Use a blank source to put a variable under "Other".
Return only variables that are valid for the element. The Activiti family, for example, lists
Flowable-only variables only for Flowable.

## Custom task initializer

A custom task often needs more than its default attributes. A work item definition, for example, declares
parameters that become data inputs and outputs. Override `customTaskInitializer` to add that engine content:

```java
@Override
public ICommand customTaskInitializer(BpmnDocument document, String elementId, CustomTaskDescriptor task) {
    // One data input per input parameter (the value is its Java type), unmapped until the user picks a mapping.
    List<Input> inputs = task.inputParameters().entrySet().stream()
            .map(e -> new Input(e.getKey(), e.getValue(), MappingKind.NONE, "", "", -1)).toList();
    List<Output> outputs = task.outputParameters().entrySet().stream()
            .map(e -> new Output(e.getKey(), e.getValue(), "", -1)).toList();
    return DataMappings.write(document, elementId, inputs, outputs);
}
```

The editor runs the returned command in the same undo step as the default attributes, right after the task is
placed, so one undo removes both. Return `null` (the default) when there is nothing to add. The command must
not change the element's id, and it should be built only from the descriptor and the document. `DataMappings`
and `MappingKind` are in `com.bpmnstudio.core.properties`.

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
