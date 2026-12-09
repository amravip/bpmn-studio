# com.bpmnstudio.runtime.activitifamily

The shared implementation of the Activiti and Flowable profiles: property sections, validators, quick fixes, built-in task types and class references. Each runtime passes its own `ActivitiDialect`, so this bundle has no engine branches.

## Key entry points

- `ActivitiFamilyRuntime` ([`src/com/bpmnstudio/runtime/activitifamily/ActivitiFamilyRuntime.java`](src/com/bpmnstudio/runtime/activitifamily/ActivitiFamilyRuntime.java)): static methods used by the two runtime bundles.
- `ActivitiDialect` ([`src/com/bpmnstudio/runtime/activitifamily/ActivitiDialect.java`](src/com/bpmnstudio/runtime/activitifamily/ActivitiDialect.java)): the constants `ACTIVITI` and `FLOWABLE`.
- `ActivitiFamilySections` and `ActivitiFamilyValidators`: the settings the editor shows, and the `<prefix>.*` rules.
- `NamespaceConversionFix`: converts between `activiti:` and `flowable:` extensions.

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). `ActivitiFamilyWiringTest` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests) covers this bundle. Saved files are also checked by the engines' own parsers in [`tests/com.bpmnstudio.engine.compat`](../../tests/com.bpmnstudio.engine.compat).

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudioruntimeactivitifamily). The XML that these settings edit is listed in [ENGINE-EXTENSIONS.md](../../docs/ENGINE-EXTENSIONS.md).
