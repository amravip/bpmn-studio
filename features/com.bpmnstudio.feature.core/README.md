# com.bpmnstudio.feature.core

The Eclipse feature "BPMN Studio — Core Modeler". It is required by every runtime feature. It ships the editor, the core model, the runtime SPI and the renderer.

## Contents

- Plug-ins: `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.renderer`, `com.bpmnstudio.ui`.
- Category in the update site: `bpmnstudio.core`.
- License: Apache-2.0.

## Files

- [`feature.xml`](feature.xml): the plug-in list, the license and the feature label.
- [`build.properties`](build.properties): `bin.includes = feature.xml`.

## Build

The feature is built by the Tycho reactor from the repository root. See [building.md](../../docs/developer/building.md).

## Reference

See [components.md](../../docs/developer/components.md#features).
