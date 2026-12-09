# BPMN Studio for Eclipse

A modern, offline-first, engine-independent OMG BPMN 2.0.2 graphical modeling plug-in and target-runtime extension framework for **Eclipse 2025-03 through latest releases (including Eclipse 2026-06+)** running on **Java 21**.

## Highlights

- **Eclipse 2025–2026+ Ready**: Built against the pinned **Eclipse 2025-03** target platform with **Java 21 (`JavaSE-21`)** and open upper version bounds so it installs cleanly on Eclipse 2025-03, 2025-06, 2025-09, 2025-12, 2026-03, 2026-06, and newer releases.
- **Zero-Loss XML Round-Trip Preservation**: Authoritative W3C DOM (`com.bpmnstudio.core`) + `XmlPreservationMerger` guarantees byte-identical no-op saves and preserves vendor namespaces, QName prefixes, `extensionElements`, CDATA sections, comments, and Choreography/Conversation roots across graphical edits.
- **Offline Bundled `bpmn-js` Canvas**: Self-contained offline `bpmn-js` bundle inside `com.bpmnstudio.renderer` with strict CSP, local-only navigation guard, SVG sanitization, and intact `bpmn.io` watermark (NFR-07, NFR-08, NFR-10).
- **Independently Installable Runtime Profiles**:
  - **Core Modeler** (`com.bpmnstudio.feature.core`) — works standalone with built-in Generic BPMN 2.0 profile.
  - **jBPM 7.74.1.Final** (`com.bpmnstudio.feature.jbpm`) — Drools namespaces, human tasks, data-only `.wid` parser, KIE validation, and quick fixes.
  - **Flowable** (`com.bpmnstudio.feature.flowable`) and **Activiti** (`com.bpmnstudio.feature.activiti`).
  - **Runtime Extension SDK & Sample** (`com.bpmnstudio.feature.sdk`) — third-party `AcmeSampleRuntime` proving extensibility with zero core edits. See [docs/RUNTIME-EXTENSIONS.md](docs/RUNTIME-EXTENSIONS.md).

## Architecture & Validation Docs

- [Specification Validation Report](docs/SPEC-VALIDATION.md)
- [ADR-001: Renderer Decision](docs/ADR-001-renderer-decision.md)
- [ADR-002: Compatibility Baseline](docs/ADR-002-compatibility-baseline.md)
- [ADR-003: XML Preservation & Security Strategy](docs/ADR-003-xml-preservation-strategy.md)
- [BPMN 2.0.2 Conformance Matrix](docs/BPMN-CONFORMANCE-MATRIX.md)

## Building from Source

### Prerequisites
- **Java 21** (e.g., Eclipse Temurin 21 or Eclipse 2025+/2026+ bundled JustJ JRE 21)
- **Node.js 20+** and **npm** (to bundle offline `bpmn-js` assets)
- **Maven 3.9+** (or included Maven Wrapper `./mvnw` / `mvnw.cmd`)

### Build Steps
```powershell
# 1. Build offline bpmn-js renderer bundle
npm --prefix plugins/com.bpmnstudio.renderer/frontend ci
npm --prefix plugins/com.bpmnstudio.renderer/frontend run build

# 2. Build all Eclipse plug-ins, run OSGi JUnit 5 tests, and generate p2 update site, SBOM & SHA-256
./mvnw clean install

# 3. Run isolated real jBPM 7.74.1.Final engine compilation & execution tests (Java 21)
./mvnw -f tests/com.bpmnstudio.jbpm.integration/pom.xml test
```

Generated release artifacts under `repository/target/`:
- `com.bpmnstudio.repository-1.1.0-SNAPSHOT.zip` (installable offline Eclipse p2 update site)
- `com.bpmnstudio.repository-1.1.0-SNAPSHOT.zip.sha256` (SHA-256 checksum)
- `bpmn-studio-sbom.json` / `bpmn-studio-sbom.xml` (CycloneDX 1.5 SBOM)

## Installing into Eclipse (2025-03 through 2026-06+)

1. Open Eclipse (`Help > Install New Software...`).
2. In **Work with**, paste the update site URL and press Enter:
   ```
   https://amravip.github.io/bpmn-studio/updates/latest/
   ```
   Offline: download `com.bpmnstudio.repository-<version>.zip` from [Releases](https://github.com/amravip/bpmn-studio/releases) and use **Add... > Archive...** instead.
3. Select **BPMN Studio — Core Modeler** and any desired runtime extensions (**jBPM**, **Flowable**, **Activiti**, **SDK**).
4. Complete the wizard and restart Eclipse.
5. Create a diagram via **File > New > Other... > BPMN Studio > BPMN 2.0 Diagram**, or open any existing `.bpmn` / `.bpmn2` file.

## Verifying Releases

Update-site artifacts are PGP-signed. The public key is in [`releng/signing-key.asc`](releng/signing-key.asc):

- Fingerprint: `F896 9F23 770B 4B48 93F9  58FD D0A8 A0D9 DCD1 AF8C`
- Eclipse shows this key in the trust dialog on first install; check that the fingerprint matches.

## Validate BPMN files in CI

`bpmn-studio-cli-<version>.jar` is attached to every [release](https://github.com/amravip/bpmn-studio/releases). It runs the same validation as the editor (OMG BPMN 2.0 XSD, core rules and target-runtime rules) without a GUI, and needs Java 21 or newer.

```bash
# Validate every .bpmn / .bpmn2 file under models/ (directories are scanned recursively)
java -jar bpmn-studio-cli-1.0.0.jar validate models/

# JUnit XML for CI test reporters; fail only on errors (the default)
java -jar bpmn-studio-cli-1.0.0.jar validate --format junit --output bpmn-report.xml models/

# Force a runtime profile instead of per-file detection; list the valid ids first
java -jar bpmn-studio-cli-1.0.0.jar --list-runtimes
java -jar bpmn-studio-cli-1.0.0.jar validate --runtime com.bpmnstudio.runtime.jbpm.7 --fail-on warning models/
```

Text output prints one line per issue, `path:elementId: SEVERITY ruleId message`, followed by a summary line:

```
examples/diagrams/validation-errors.bpmn:End_Done: ERROR core.endEvent.outgoingFlow End event 'End_Done' cannot have an outgoing sequence flow ('Flow_OutOfEnd').
examples/diagrams/validation-errors.bpmn:Task_Orphan: WARNING core.flowNode.disconnected Flow node 'Task_Orphan' has no incoming or outgoing sequence flows in executable process.
Checked 1 file(s): 3 error(s), 1 warning(s), 0 info(s); 1 file(s) at or above fail-on=error: FAILED
```

| Option | Values (default) | Meaning |
|---|---|---|
| `--runtime` | `auto`, `generic`, or a runtime id (`auto`) | `auto` detects the runtime per file; an unknown id is a usage error |
| `--fail-on` | `error`, `warning`, `never` (`error`) | Lowest severity that makes the run fail |
| `--format` | `text`, `json`, `junit` (`text`) | JSON is `{files:[{path, runtime, issues}], summary}`; JUnit has one failure per failing file |
| `--output` | file path | Write the report to a file; stdout then gets only the summary line |
| `--list-runtimes` | | Print runtime ids and names, then exit |

Exit codes: `0` no issue at or above the threshold, `1` issues at or above the threshold, `2` usage error, unreadable path or no input files. A file that cannot be parsed (malformed XML, DOCTYPE or external entities, or over the size limit) is reported as an `ERROR` for that file and does not stop the run. The tool never fetches anything over the network and never runs scripts or expressions from the models. Directory scans skip `target/`, `node_modules/` and `.git/`, and do not follow symlinks.

GitHub Actions example, pinned to a release:

```yaml
- name: Validate BPMN files
  env:
    GH_TOKEN: ${{ github.token }}
    BPMN_STUDIO_VERSION: "1.0.0"
  run: |
    gh release download "v$BPMN_STUDIO_VERSION" --repo amravip/bpmn-studio \
      --pattern "bpmn-studio-cli-$BPMN_STUDIO_VERSION.jar" --dir "$RUNNER_TEMP"
    java -jar "$RUNNER_TEMP/bpmn-studio-cli-$BPMN_STUDIO_VERSION.jar" \
      validate --format junit --output bpmn-report.xml models/
```

Without `gh`, download the same asset with `curl -fsSL -o bpmn-studio-cli.jar https://github.com/amravip/bpmn-studio/releases/download/v1.0.0/bpmn-studio-cli-1.0.0.jar`.

## License

Original source code is licensed under the **Apache License, Version 2.0 (Apache-2.0)** (`LICENSE`). See `NOTICE` for third-party licenses including the `bpmn.io` License.
