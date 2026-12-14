# BPMN Studio for Eclipse

[![Build](https://github.com/amravip/bpmn-studio/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/amravip/bpmn-studio/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/amravip/bpmn-studio)](https://github.com/amravip/bpmn-studio/releases/latest)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

BPMN Studio is a graphical BPMN 2.0.2 modeler for the Eclipse IDE. It edits standard `.bpmn` and `.bpmn2` files and adds engine-specific support for Activiti, Flowable and jBPM through optional runtime profiles. Service tasks, listeners, forms and timers are wired to your Java code from a properties panel, so the XML does not have to be edited by hand.

**Status:** version 1.1.1 is released and signed, and its test suites pass on Windows, Linux and macOS. See [Production readiness](docs/PRODUCTION-READINESS.md) for what is verified and what is still open.

![A Flowable service task wired to a Java class, with field injection in the properties panel](docs/marketplace/screenshots/01-flowable-service-task.png)

## Contents

- [Features](#features)
- [Compatibility](#compatibility)
- [Installation](#installation)
- [Quick start](#quick-start)
- [Components](#components)
- [Command-line validator](#command-line-validator)
- [Documentation](#documentation)
- [Building from source](#building-from-source)
- [Release verification](#release-verification)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Graphical editor.** A bundled [bpmn-js](https://bpmn.io) canvas runs inside Eclipse with a palette, properties panel, Outline view, XML source tab, undo/redo and SVG/PNG export. The canvas follows the Eclipse light or dark theme.
- **Java wiring without XML.** For Activiti and Flowable you can set a service task's Java class, delegate expression or expression, and browse, create or open the class. The panel also edits field injection, execution and task listeners, user task assignment and forms, call activity mappings, multi-instance, async and retry settings, and mail, shell and HTTP tasks.
- **Zero-loss XML.** Saving an unchanged file writes the original bytes. Edits change only the parts they touch and keep vendor namespaces, `extensionElements`, comments, CDATA sections and unrelated diagram elements.
- **Layered validation.** BPMN 2.0.2 schema checks, core modeling rules and engine-specific rules appear as Eclipse problem markers and on the canvas, with quick fixes where available.
- **Secure and offline.** XML parsing is hardened (no DTDs or external entities, bounded size and depth). The canvas needs no network access. Scripts, expressions, `.wid` handlers and user classes are never executed while modeling.
- **Extensible.** Further engines can be added as separate plug-ins through the runtime extension API, without changing the core.
- **CI support.** A standalone command-line validator runs the same checks in a build pipeline.

## Compatibility

| Item | Supported |
|---|---|
| Eclipse IDE | 2025-03 or newer (tested through 2026-09) |
| Java | 21 or newer |
| Operating systems | Windows, Linux, macOS |
| Activiti | 5.x - 9.x (saved files are checked by the Activiti 5.22, 6.0 and 9.0 XML converters) |
| Flowable | 6.x - 8.x (saved files are checked by the Flowable 6.0 and 8.0 XML converters) |
| jBPM | 7.74.1.Final |
| Other engines | Generic BPMN 2.0 profile (schema and core rules only) |

Details: [ADR-002 Compatibility baseline](docs/ADR-002-compatibility-baseline.md).

## Installation

1. In Eclipse, open **Help > Install New Software...**.
2. In **Work with**, enter the update site and press Enter:

   ```text
   https://amravip.github.io/bpmn-studio/updates/latest/
   ```

3. Select **BPMN Studio - Core Modeler** and the runtime extensions you need (Activiti, Flowable, jBPM, SDK), then finish the wizard and restart Eclipse.

For offline installation, download `com.bpmnstudio.repository-<version>.zip` from [Releases](https://github.com/amravip/bpmn-studio/releases) and add it with **Add... > Archive...**. See the [installation guide](docs/user-guide/installation.md) for updating, uninstalling and signature checks.

## Quick start

1. Choose **File > New > Other... > BPMN Studio > BPMN 2.0 Diagram** and pick the target engine. You can also open any existing `.bpmn` or `.bpmn2` file.
2. Draw the process on the **Diagram** tab and set element properties in the panel on the right.
3. Save. Problems appear in the **Problems** view and on the canvas, and quick fixes are offered where available.

The engine profile for each file is chosen in this order: file override, project setting, workspace setting, auto-detection from the file content, and finally Generic BPMN 2.0. See [Getting started](docs/user-guide/getting-started.md). Sample diagrams are in [examples/diagrams](examples/diagrams).

## Components

### Installable features

| Feature | Required | Provides |
|---|---|---|
| `com.bpmnstudio.feature.core` | Yes | Editor, renderer, validation and the Generic BPMN 2.0 profile |
| `com.bpmnstudio.feature.activiti` | No | Activiti 5.x - 9.x profile |
| `com.bpmnstudio.feature.flowable` | No | Flowable 6.x - 8.x profile |
| `com.bpmnstudio.feature.jbpm` | No | jBPM 7.74.1.Final profile, including `.wid` work item definitions |
| `com.bpmnstudio.feature.sdk` | No | Runtime extension SDK and a sample runtime |

### Source modules

| Module | Role |
|---|---|
| [`plugins/com.bpmnstudio.core`](plugins/com.bpmnstudio.core) | Document model, commands, XML security and preservation, schema and core validation |
| [`plugins/com.bpmnstudio.runtime.api`](plugins/com.bpmnstudio.runtime.api) | Engine-neutral runtime API, extension points and runtime registry |
| [`plugins/com.bpmnstudio.runtime.activitifamily`](plugins/com.bpmnstudio.runtime.activitifamily) | Property sections and rules shared by Activiti and Flowable |
| [`plugins/com.bpmnstudio.runtime.activiti`](plugins/com.bpmnstudio.runtime.activiti) | Activiti runtime profile |
| [`plugins/com.bpmnstudio.runtime.flowable`](plugins/com.bpmnstudio.runtime.flowable) | Flowable runtime profile |
| [`plugins/com.bpmnstudio.runtime.jbpm`](plugins/com.bpmnstudio.runtime.jbpm) | jBPM runtime profile and data-only `.wid` parser |
| [`plugins/com.bpmnstudio.renderer`](plugins/com.bpmnstudio.renderer) | Offline bpmn-js canvas hosted in an SWT browser |
| [`plugins/com.bpmnstudio.ui`](plugins/com.bpmnstudio.ui) | Editor, properties panel, markers and quick fixes, wizard, preferences |
| [`examples/com.bpmnstudio.runtime.sample`](examples/com.bpmnstudio.runtime.sample) | Sample third-party runtime built only on the public API |
| [`tools/bpmn-studio-cli`](tools/bpmn-studio-cli) | Headless command-line validator |
| [`tests`](tests) | OSGi tests, jBPM engine tests and Activiti/Flowable converter compatibility tests |
| [`features`](features), [`repository`](repository) | Eclipse features and the p2 update site with SBOM |

Each module has its own README. The full reference is in [docs/developer/components.md](docs/developer/components.md).

## Command-line validator

`bpmn-studio-cli-<version>.jar` is attached to every [release](https://github.com/amravip/bpmn-studio/releases). It runs the editor's validation without a GUI and needs Java 21 or newer.

```bash
java -jar bpmn-studio-cli-1.1.1.jar validate models/
java -jar bpmn-studio-cli-1.1.1.jar validate --format junit --output bpmn-report.xml models/
```

Options, exit codes and CI examples are in the [CLI guide](docs/user-guide/cli.md).

## Documentation

| Guide | For |
|---|---|
| [User guide](docs/user-guide/README.md) | Installing, the editor, Activiti/Flowable, jBPM, validation, CLI, troubleshooting |
| [Production readiness](docs/PRODUCTION-READINESS.md) | What is verified for the current release, how, and what is still open |
| [Field reference](docs/user-guide/fields/README.md) | Every property field of each engine profile, with its kind and help text |
| [Known limitations](docs/user-guide/known-limitations.md) | Current constraints and their workarounds |
| [Developer guide](docs/developer/README.md) | Architecture, component reference, building, extending, releasing |
| [Runtime extensions](docs/RUNTIME-EXTENSIONS.md) | Writing your own engine profile |
| [Architecture decisions](docs/developer/README.md#architecture-decisions) | ADR-001 renderer, ADR-002 compatibility, ADR-003 XML preservation and security |
| [Changelog](CHANGELOG.md) | Changes in each release |

## Building from source

Prerequisites: JDK or JRE 21, Node.js with npm, and the included Maven Wrapper.

```bash
npm --prefix plugins/com.bpmnstudio.renderer/frontend ci
npm --prefix plugins/com.bpmnstudio.renderer/frontend run build
./mvnw clean install          # on Windows: .\mvnw.cmd clean install
```

The installable update site is written to `repository/target/`. The engine integration tests, the CLI build and the development setup are described in [docs/developer/building.md](docs/developer/building.md).

## Release verification

Releases are PGP-signed and published with a SHA-256 checksum and a CycloneDX SBOM. The public key is [`releng/signing-key.asc`](releng/signing-key.asc), fingerprint `F896 9F23 770B 4B48 93F9  58FD D0A8 A0D9 DCD1 AF8C`. Eclipse shows this key in its trust dialog on first install; check that the fingerprint matches. To report a vulnerability, see [SECURITY.md](SECURITY.md).

## Contributing

Bug reports and feature requests go to [GitHub issues](https://github.com/amravip/bpmn-studio/issues). Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

The original source code is licensed under the [Apache License 2.0](LICENSE). The bundled bpmn-js is used under the bpmn.io License, which requires its watermark to stay visible. See [NOTICE](NOTICE) for third-party licenses.
