# Building and testing

This page describes how to build BPMN Studio for Eclipse, how to run its test suites, how to run the editor from an Eclipse PDE workspace, and what the continuous integration (CI) workflow does. The commands match `CLAUDE.md` and `.github/workflows/build.yml`.

## Prerequisites

| Requirement | Version | Notes |
|---|---|---|
| JDK | 21 | Set `JAVA_HOME` to a Java 21 installation before running Maven. CI uses Temurin 21. Tycho compiles with the Eclipse compiler, so a JRE is enough for the build. An Eclipse installation's bundled JustJ runtime also works. |
| JDK | 25 | Only for the Activiti 9.0.0 compatibility test, because Activiti 9.0.0 is compiled for Java 25. |
| Node.js | 22 | CI uses Node 22 with the npm cache. `plugins/com.bpmnstudio.renderer/frontend/package.json` has no `engines` field, so the version is not enforced. |
| Maven | 3.9.9 | Not needed on the path. Use the wrapper (`mvnw.cmd` or `./mvnw`), which downloads Maven 3.9.9 as set in `.mvn/wrapper/maven-wrapper.properties`. |
| Network access | | Tycho downloads the target platform from `https://download.eclipse.org/releases/2025-03`, and Maven and npm download their dependencies. |
| Eclipse | 2025-03 or later | Needed to run or install the built plug-ins ([ADR-002](../ADR-002-compatibility-baseline.md)). |
| Operating system | Windows 11 x64 (primary) | Linux uses WebKitGTK and macOS uses WKWebView for the embedded canvas ([ADR-001](../ADR-001-renderer-decision.md)). CI builds on Windows, Linux and macOS. |

The project builds with `maven.compiler.release` 21 and targets `JavaSE-21`.

## Build order

The renderer frontend must be built before Maven. The bundle `com.bpmnstudio.renderer` packages `plugins/com.bpmnstudio.renderer/web/dist/`, which the frontend build creates. The output is not committed (it is listed in `.gitignore`), and the editor cannot show its canvas without it.

### 1. Build the offline bpmn-js bundle

PowerShell:

```powershell
npm --prefix plugins/com.bpmnstudio.renderer/frontend ci
npm --prefix plugins/com.bpmnstudio.renderer/frontend run build
```

Bash:

```bash
npm --prefix plugins/com.bpmnstudio.renderer/frontend ci
npm --prefix plugins/com.bpmnstudio.renderer/frontend run build
```

The output goes to `plugins/com.bpmnstudio.renderer/web/dist/` (`bpmn-studio-canvas.js`, `bpmn-studio-canvas.css` and `index.html`).

### 2. Build the bundles, run the OSGi tests and package the p2 repository

PowerShell:

```powershell
.\mvnw.cmd clean install
```

Bash:

```bash
./mvnw clean install
```

This builds the reactor, runs the tests in `tests/com.bpmnstudio.tests` under tycho-surefire (headless), and writes the p2 site and archives to `repository/target/`. Use `install`, not `verify`, when a later step depends on the installed artifacts. The isolated modules in steps 3 to 4 read `com.bpmnstudio.core` and the other bundles from the local Maven repository.

### 3. Run the jBPM engine tests

These tests run saved diagrams on the real jBPM 7.74.1.Final engine. The module is outside the reactor and needs step 2 first.

PowerShell:

```powershell
.\mvnw.cmd -f tests/com.bpmnstudio.jbpm.integration/pom.xml test
```

Bash:

```bash
./mvnw -f tests/com.bpmnstudio.jbpm.integration/pom.xml test
```

The `cvc-elt` ERROR lines in the output come from jBPM's lenient XSD check. They are expected and do not fail the run.

### 3b. Run the Activiti and Flowable converter compatibility tests

These tests parse saved files with each engine's own `BpmnXMLConverter`. Run each pair of engine versions separately.

PowerShell:

```powershell
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=5.22.0 -Dflowable.version=6.0.0
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=6.0.0 -Dflowable.version=6.0.0
```

Bash:

```bash
./mvnw -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=5.22.0 -Dflowable.version=6.0.0
./mvnw -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=6.0.0 -Dflowable.version=6.0.0
```

The latest engine versions are the defaults (Activiti 9.0.0 and Flowable 8.0.0). Run them with a JDK 25 `JAVA_HOME`.

PowerShell:

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-25'
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test
```

Bash:

```bash
JAVA_HOME=/path/to/jdk-25 ./mvnw -f tests/com.bpmnstudio.engine.compat/pom.xml test
```

### 4. Build and test the CLI validator

The `tools/bpmn-studio-cli` module is plain Maven and is outside the reactor. It needs step 2 first. It runs its unit tests, shades the runtime into one jar, and then runs the integration test against that jar.

PowerShell:

```powershell
.\mvnw.cmd -f tools/bpmn-studio-cli/pom.xml clean verify
java -jar tools/bpmn-studio-cli/target/bpmn-studio-cli-1.1.0-SNAPSHOT.jar validate examples/diagrams/order-approval.bpmn
```

Bash:

```bash
./mvnw -f tools/bpmn-studio-cli/pom.xml clean verify
java -jar tools/bpmn-studio-cli/target/bpmn-studio-cli-1.1.0-SNAPSHOT.jar validate examples/diagrams/order-approval.bpmn
```

The exit code is 0 when no issue reaches the `--fail-on` threshold, 1 when one does, and 2 for usage errors. Run `java -jar <jar> --help` for the options.

## Running a single test

The full reactor compiles changed plug-ins, but only one test class runs:

```powershell
.\mvnw.cmd verify -Dtest=XmlSecurityAndPreservationTest -Dsurefire.failIfNoSpecifiedTests=false
```

The faster form tests the bundles last installed in the local Maven repository. Run it only after `mvnw install`, because it does not rebuild the plug-ins:

```powershell
.\mvnw.cmd verify -pl tests/com.bpmnstudio.tests -Dtest=XmlSecurityAndPreservationTest
```

A single jBPM test:

```powershell
.\mvnw.cmd -f tests/com.bpmnstudio.jbpm.integration/pom.xml test -Dtest=JbpmEngineRoundTripExecutionTest
```

The same forms work with `./mvnw` in Bash.

## Running the editor from Eclipse PDE

Use an Eclipse IDE for Eclipse Committers or Eclipse IDE for RCP and RAP Developers, version 2025-03 or later, with the Plug-in Development Environment (PDE) installed. Complete step 1 and step 2 first, so that `web/dist/` exists.

1. **Import the projects.** Use **File > Import > Existing Projects into Workspace** and select the repository root, then import the plug-in folders you need, for example `plugins/com.bpmnstudio.core`, `plugins/com.bpmnstudio.runtime.api`, `plugins/com.bpmnstudio.renderer` and `plugins/com.bpmnstudio.ui`.
2. **Set the target platform.** Open `releng/target-platform/com.bpmnstudio.target.target` in Eclipse and set it as the active target platform. The target platform is the Eclipse 2025-03 release defined in that file ([ADR-002](../ADR-002-compatibility-baseline.md)).
3. **Create a launch configuration.** The repository does not contain a committed `.launch` file. Create an **Eclipse Application** run configuration, select the workspace plug-ins you want to test, and run it.
4. **Check the canvas.** If the canvas shows "Unable to initialize embedded BPMN diagram canvas", `web/dist/` is missing or incomplete. Run the frontend build again.

Do not point visual QA scripts at the Eclipse you develop in. The QA procedure uses a separate Eclipse installation ([releng/qa/README.md](../../releng/qa/README.md)).

## Visual QA

UI changes need screenshots of the running editor, in light and dark themes at 100% and 200% scaling. The Windows QA helper `releng/qa/eclipse-qa.ps1` installs the local p2 build into a separate Eclipse and captures the editor. See [releng/qa/README.md](../../releng/qa/README.md) and [UX-GUIDELINES.md](../UX-GUIDELINES.md).

## Continuous integration

The workflow [`.github/workflows/build.yml`](../../.github/workflows/build.yml) runs on pushes and pull requests to `main`.

| Job | Platforms | Steps |
|---|---|---|
| `build` | `windows-latest`, `ubuntu-latest`, `macos-latest` (Temurin 21, Node 22) | Frontend `npm ci` and `npm run build`; `./mvnw clean install`; the jBPM tests; the compatibility tests for Activiti 5.22.0 and 6.0.0 with Flowable 6.0.0; the CLI `clean verify` and a smoke run on `order-approval.bpmn` and `jbpm-order-approval.bpmn2`; then, after switching to Temurin 25, the compatibility test for Activiti 9.0.0 with Flowable 8.0.0 |

On Windows with Java 21 the job also uploads the p2 repository zip, its checksum and the SBOM files as the artifact `bpmn-studio-p2-repository`.

The CI has no separate lint step. Tests are the verification.

Tagged releases use a separate workflow. See [releasing.md](releasing.md).
