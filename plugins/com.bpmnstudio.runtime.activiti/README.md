# com.bpmnstudio.runtime.activiti

The Activiti runtime profile, registered as "Activiti 5.x - 9.x". It declares the `activiti` namespace (`http://activiti.org/bpmn`), detects Activiti files, and delegates its settings to the shared family bundle.

## Key entry points

- `ActivitiTargetRuntime` ([`src/com/bpmnstudio/runtime/activiti/ActivitiTargetRuntime.java`](src/com/bpmnstudio/runtime/activiti/ActivitiTargetRuntime.java)): the `ITargetRuntime` implementation. It passes `ActivitiDialect.ACTIVITI` to `ActivitiFamilyRuntime`.
- [`plugin.xml`](plugin.xml): the `targetRuntime` registration.

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). Tests for this profile are `ActivitiFamilyWiringTest` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests). The parser tests for Activiti 5.22.0, 6.0.0 and 9.0.0 are in [`tests/com.bpmnstudio.engine.compat`](../../tests/com.bpmnstudio.engine.compat). Activiti 9.0.0 requires JDK 25.

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudioruntimeactiviti) and [ENGINE-EXTENSIONS.md](../../docs/ENGINE-EXTENSIONS.md).
