# com.bpmnstudio.runtime.sample

A complete third-party runtime, "Acme Sample Engine 1.0 (SDK Example)". It shows detection, vendor namespaces, property sections with a table field, a custom task, a palette entry and a validator, all without any change to the core bundles.

## Key entry points

- `AcmeSampleRuntime` ([`src/com/bpmnstudio/runtime/sample/AcmeSampleRuntime.java`](src/com/bpmnstudio/runtime/sample/AcmeSampleRuntime.java)): the `ITargetRuntime` implementation.
- [`plugin.xml`](plugin.xml): the `targetRuntime` registration with id `com.bpmnstudio.runtime.sample.acme`.

## Build and test

The bundle is part of the reactor and ships in the SDK feature. Build as described in [building.md](../../docs/developer/building.md). The acceptance test is `thirdPartyAcmeSampleRuntimeValidatesWithoutCoreChanges` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests).

## Reference

Use this bundle as a template for your own runtime. The step-by-step guide is [extending.md](../../docs/developer/extending.md). See [components.md](../../docs/developer/components.md#combpmnstudioruntimesample) for details, and [RUNTIME-EXTENSIONS.md](../../docs/RUNTIME-EXTENSIONS.md) for the contract.
