# com.bpmnstudio.feature.sdk

The Eclipse feature "BPMN Studio — Runtime Extension SDK & Sample Runtime". It ships the sample third-party runtime, which you can use as a template for your own runtime.

## Contents

- Plug-ins: `com.bpmnstudio.runtime.sample`.
- Requires: `com.bpmnstudio.feature.core` at version 1.1.0 or later.
- Category in the update site: `bpmnstudio.sdk`.
- License: Apache-2.0.

## Files

- [`feature.xml`](feature.xml): the plug-in list, the requirement and the license.
- [`build.properties`](build.properties): `bin.includes = feature.xml`.

## Build

The feature is built by the Tycho reactor from the repository root. See [building.md](../../docs/developer/building.md). To write your own runtime, start with [extending.md](../../docs/developer/extending.md).

## Reference

See [components.md](../../docs/developer/components.md#features).
