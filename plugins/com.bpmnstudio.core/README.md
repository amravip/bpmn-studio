# com.bpmnstudio.core

The authoritative BPMN model of BPMN Studio. It holds the DOM-backed document, the undoable commands, XML security and preservation, the property model, and the core validators. It contains no engine-specific code.

## Key entry points

- `BpmnDocument` ([`src/com/bpmnstudio/core/model/BpmnDocument.java`](src/com/bpmnstudio/core/model/BpmnDocument.java)): loads a file, gives access to the DOM, and returns the bytes to save. Unchanged documents return the original bytes.
- `CommandStack` and `ICommand` ([`src/com/bpmnstudio/core/command/`](src/com/bpmnstudio/core/command/)): every model edit is a command, so it can be undone.
- `XmlSecurity` and `XmlPreservationMerger` ([`src/com/bpmnstudio/core/xml/`](src/com/bpmnstudio/core/xml/)): hardened parsing, and the merge of canvas edits into the original DOM.
- `BpmnSchemaValidator` and `CoreBpmnValidator` ([`src/com/bpmnstudio/core/validation/`](src/com/bpmnstudio/core/validation/)): the first two validation layers. The OMG XSD files are in `schemas/`.

## Build and test

This bundle has no standalone build in the documented workflow. Build the reactor as described in [building.md](../../docs/developer/building.md). Its tests are in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests).

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudiocore) for the API status, dependencies and feature membership. The design is described in [architecture.md](../../docs/developer/architecture.md).
