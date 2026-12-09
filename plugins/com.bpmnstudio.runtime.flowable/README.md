# com.bpmnstudio.runtime.flowable

The Flowable runtime profile, registered as "Flowable 6.x - 8.x". It declares the `flowable` namespace (`http://flowable.org/bpmn`), detects Flowable files, and delegates its settings to the shared family bundle.

## Key entry points

- `FlowableTargetRuntime` ([`src/com/bpmnstudio/runtime/flowable/FlowableTargetRuntime.java`](src/com/bpmnstudio/runtime/flowable/FlowableTargetRuntime.java)): the `ITargetRuntime` implementation. It passes `ActivitiDialect.FLOWABLE` to `ActivitiFamilyRuntime`.
- [`plugin.xml`](plugin.xml): the `targetRuntime` registration.

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). Tests for this profile are `ActivitiFamilyWiringTest` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests). The parser tests for Flowable 6.0.0 and 8.0.0 are in [`tests/com.bpmnstudio.engine.compat`](../../tests/com.bpmnstudio.engine.compat).

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudioruntimeflowable) and [ENGINE-EXTENSIONS.md](../../docs/ENGINE-EXTENSIONS.md).
