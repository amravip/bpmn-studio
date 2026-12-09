# Developer documentation

This index lists the documentation for people who build, extend or contribute to BPMN Studio for Eclipse. For installing and using the editor, see the [user guide](../user-guide/) and the root [README.md](../../README.md).

## Start here

| Document | Description |
|---|---|
| [architecture.md](architecture.md) | Module layers, the semantic model, the Java and JavaScript bridge, XML preservation, security controls, runtime resolution, validation and threading. |
| [components.md](components.md) | Reference for every module: bundle identity, API status, key classes, extension points, dependencies, features and tests. |
| [building.md](building.md) | Prerequisites, the build order and commands, running a single test, running the editor from Eclipse PDE, and the CI workflow. |
| [extending.md](extending.md) | Short guide to writing an engine runtime, using the sample runtime as the worked example. |
| [releasing.md](releasing.md) | Versioning, the release tag, what the release workflow does, the update site layout and the release assets. |

Project-level documents are [CONTRIBUTING.md](../../CONTRIBUTING.md), [CHANGELOG.md](../../CHANGELOG.md) and [SECURITY.md](../../SECURITY.md).

## Architecture decisions

| Document | Description |
|---|---|
| [ADR-001: Renderer decision](../ADR-001-renderer-decision.md) | Why the canvas is bpmn-js in an SWT browser, with a Java-owned DOM model. |
| [ADR-002: Compatibility baseline](../ADR-002-compatibility-baseline.md) | The pinned Eclipse, Java, Maven, bpmn-js, jBPM, Flowable and Activiti versions. |
| [ADR-003: XML preservation and security](../ADR-003-xml-preservation-strategy.md) | Hardened XML parsing, byte-identical saves, canvas merge rules and atomic writes. |

## Extension and engine reference

| Document | Description |
|---|---|
| [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md) | The `ITargetRuntime` contract, the `targetRuntime` extension point and the reserved extension points. |
| [ENGINE-EXTENSIONS.md](../ENGINE-EXTENSIONS.md) | The Activiti and Flowable XML extensions, which settings the editor edits, and the findings of the engine parser tests. |

## Quality and product

| Document | Description |
|---|---|
| [SPEC-VALIDATION.md](../SPEC-VALIDATION.md) | Validation of the product requirements and the resolutions recorded for them. |
| [BPMN-CONFORMANCE-MATRIX.md](../BPMN-CONFORMANCE-MATRIX.md) | BPMN 2.0.2 elements, and which of them are rendered, editable, preserved and validated. |
| [UX-GUIDELINES.md](../UX-GUIDELINES.md) | The rules for editor UI changes, and the definition of done for them. |
| [ROADMAP.md](../ROADMAP.md) | Status of planned work, with the priorities and the gaps compared with the Eclipse BPMN2 Modeler. |
| [releng/qa/README.md](../../releng/qa/README.md) | Visual QA procedure for the running editor on Windows. |

## Module READMEs

Each module directory has a short README that points back to its section in [components.md](components.md).

- Bundles: [core](../../plugins/com.bpmnstudio.core/README.md), [runtime.api](../../plugins/com.bpmnstudio.runtime.api/README.md), [renderer](../../plugins/com.bpmnstudio.renderer/README.md), [ui](../../plugins/com.bpmnstudio.ui/README.md), [runtime.activitifamily](../../plugins/com.bpmnstudio.runtime.activitifamily/README.md), [runtime.activiti](../../plugins/com.bpmnstudio.runtime.activiti/README.md), [runtime.flowable](../../plugins/com.bpmnstudio.runtime.flowable/README.md), [runtime.jbpm](../../plugins/com.bpmnstudio.runtime.jbpm/README.md)
- Examples: [runtime.sample](../../examples/com.bpmnstudio.runtime.sample/README.md), [diagrams](../../examples/diagrams/README.md)
- Features: [core](../../features/com.bpmnstudio.feature.core/README.md), [jbpm](../../features/com.bpmnstudio.feature.jbpm/README.md), [flowable](../../features/com.bpmnstudio.feature.flowable/README.md), [activiti](../../features/com.bpmnstudio.feature.activiti/README.md), [sdk](../../features/com.bpmnstudio.feature.sdk/README.md)
- Packaging and tools: [repository](../../repository/README.md), [releng/target-platform](../../releng/target-platform/README.md), [tools/bpmn-studio-cli](../../tools/bpmn-studio-cli/README.md)
- Tests: [tests/com.bpmnstudio.tests](../../tests/com.bpmnstudio.tests/README.md), [tests/com.bpmnstudio.jbpm.integration](../../tests/com.bpmnstudio.jbpm.integration/README.md), [tests/com.bpmnstudio.engine.compat](../../tests/com.bpmnstudio.engine.compat/README.md)
