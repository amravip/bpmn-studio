# com.bpmnstudio.feature.jbpm

The Eclipse feature "BPMN Studio — jBPM Runtime Extension (7.74.1.Final)". It adds the jBPM runtime profile to the Core Modeler.

## Contents

- Plug-ins: `com.bpmnstudio.runtime.jbpm`.
- Requires: `com.bpmnstudio.feature.core` at version 1.1.0 or later.
- Category in the update site: `bpmnstudio.runtimes`.
- License: Apache-2.0.

## Files

- [`feature.xml`](feature.xml): the plug-in list, the requirement and the license.
- [`build.properties`](build.properties): `bin.includes = feature.xml`.

## Build

The feature is built by the Tycho reactor from the repository root. See [building.md](../../docs/developer/building.md). The runtime's tests are described in [the runtime README](../../plugins/com.bpmnstudio.runtime.jbpm/README.md).

## Reference

See [components.md](../../docs/developer/components.md#features).
