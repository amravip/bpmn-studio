# com.bpmnstudio.feature.activiti

The Eclipse feature "BPMN Studio - Activiti Runtime Extension". It adds the Activiti runtime profile and the shared Activiti and Flowable family bundle to the Core Modeler.

## Contents

- Plug-ins: `com.bpmnstudio.runtime.activitifamily`, `com.bpmnstudio.runtime.activiti`.
- Requires: `com.bpmnstudio.feature.core` at version 1.1.0 or later.
- Category in the update site: `bpmnstudio.runtimes`.
- License: Apache-2.0.

## Files

- [`feature.xml`](feature.xml): the plug-in list, the requirement and the license.
- [`build.properties`](build.properties): `bin.includes = feature.xml`.

## Build

The feature is built by the Tycho reactor from the repository root. See [building.md](../../docs/developer/building.md).

## Reference

See [components.md](../../docs/developer/components.md#features).
