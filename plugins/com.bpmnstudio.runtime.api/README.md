# com.bpmnstudio.runtime.api

The engine-neutral SPI for BPMN Studio runtimes. It defines `ITargetRuntime`, the descriptors that runtimes return, the registry that resolves the active runtime, and the Generic fallback.

## Key entry points

- `ITargetRuntime` ([`src/com/bpmnstudio/runtime/api/ITargetRuntime.java`](src/com/bpmnstudio/runtime/api/ITargetRuntime.java)): the contract a runtime implements. Only four methods are required.
- `RuntimeRegistry` ([`src/com/bpmnstudio/runtime/api/RuntimeRegistry.java`](src/com/bpmnstudio/runtime/api/RuntimeRegistry.java)): loads runtimes from the `targetRuntime` extension point, resolves the active runtime, and runs the layered validation.
- `GenericBpmnRuntime`: the fallback used when nothing else matches.
- The extension point schema is [`schema/targetRuntime.exsd`](schema/targetRuntime.exsd). The ten reserved points are in [`schema/extensionGeneric.exsd`](schema/extensionGeneric.exsd).

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). The registry and precedence tests are in `RuntimeFrameworkAndProfilesTest` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests).

## Reference

The contract for runtime authors is in [RUNTIME-EXTENSIONS.md](../../docs/RUNTIME-EXTENSIONS.md). See [components.md](../../docs/developer/components.md#combpmnstudioruntimeapi) for the details and [extending.md](../../docs/developer/extending.md) for a walkthrough.
