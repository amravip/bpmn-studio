# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

BPMN Studio for Eclipse: an engine-independent BPMN 2.0.2 graphical modeler built as Eclipse/OSGi plug-ins (Tycho 4, Java 21, target platform Eclipse 2025-03 in `releng/target-platform`). **Read `AGENTS.md` first** — its architecture rules (single semantic model, engine independence, zero-loss XML, security hardening, bpmn.io watermark) are binding.

## Build & test

Order matters: the renderer frontend must be built before Maven, because `com.bpmnstudio.renderer/build.properties` packages `web/dist/`.

```powershell
# 1. Offline bpmn-js bundle (esbuild) -> plugins/com.bpmnstudio.renderer/web/dist/
npm --prefix plugins/com.bpmnstudio.renderer/frontend ci
npm --prefix plugins/com.bpmnstudio.renderer/frontend run build

# 2. All bundles + OSGi JUnit 5 tests (tycho-surefire, headless) + p2 site/SBOM in repository/target/
.\mvnw.cmd clean install        # use install, not just verify, if you will run step 3

# 3. Isolated plain-Maven jBPM 7.74.1.Final engine tests (NOT in the reactor;
#    depends on com.bpmnstudio.core 1.1.0-SNAPSHOT from the local repo, so run step 2 first)
.\mvnw.cmd -f tests/com.bpmnstudio.jbpm.integration/pom.xml test

# 3b. Isolated plain-Maven Activiti and Flowable converter compatibility tests (NOT in the reactor; run step 2 first).
#     BPMN saved by the Activiti/Flowable editing is parsed by the real engine BpmnXMLConverter. Run each pair:
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=5.22.0 -Dflowable.version=6.0.0
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=6.0.0 -Dflowable.version=6.0.0
#     Latest (defaults 9.0.0 / 8.0.0): Activiti 9.0.0 is compiled for Java 25, so run it with a JDK 25 JAVA_HOME.
.\mvnw.cmd -f tests/com.bpmnstudio.engine.compat/pom.xml test

# 4. Headless CI validator (tools/bpmn-studio-cli, plain Maven, NOT in the reactor; run step 2 first).
#    Unit tests, then shade into bpmn-studio-cli-<ver>.jar and run the IT against that jar.
.\mvnw.cmd -f tools/bpmn-studio-cli/pom.xml clean verify
```

Single test class:
```powershell
# Full reactor so plug-in source changes are compiled, but only one test class runs:
.\mvnw.cmd verify -Dtest=XmlSecurityAndPreservationTest -Dsurefire.failIfNoSpecifiedTests=false
# Faster, but tests the plug-ins last INSTALLED in ~/.m2 (-am does not rebuild them: the test
# plug-in resolves them via p2, not Maven deps). Only valid right after `mvnw install`:
.\mvnw.cmd verify -pl tests/com.bpmnstudio.tests -Dtest=XmlSecurityAndPreservationTest
.\mvnw.cmd -f tests/com.bpmnstudio.jbpm.integration/pom.xml test -Dtest=JbpmEngineRoundTripExecutionTest
```
Maven must run on Java 21 (`JAVA_HOME`); a JRE is enough since Tycho compiles with JDT, so an Eclipse install's bundled JustJ JRE (`plugins/org.eclipse.justj.openjdk.hotspot.jre.full.*/jre`) works. The jBPM test logs `ExtensibleXmlParser ... cvc-elt` ERROR lines from jBPM's lenient XSD check; they are expected and non-fatal.

All OSGi tests live in one fragment-style test plug-in, `tests/com.bpmnstudio.tests` (`eclipse-test-plugin`, `useUIHarness=false`); its surefire config explicitly adds the jBPM/Flowable/Activiti/sample runtime bundles to the test runtime. CI (`.github/workflows/build.yml`) runs the same three steps on Windows/Linux/macOS. There is no separate lint step.

## Releasing

Push a `vX.Y.Z` tag → `.github/workflows/release.yml`: runs `tycho-versions-plugin:set-version` (CI only, never committed; the jBPM test pom is outside the reactor and gets `-Dbpmnstudio.version`), builds, optionally PGP-signs (`-Psign` profile in `repository/pom.xml`; `tycho.pgp.signer.bc.secretKeys` is a **file path**, passphrase via `MAVEN_GPG_PASSPHRASE`), then `releng/publish-p2-site.sh` stages `updates/<ver>/`, `updates/latest/` and a p2 composite at `updates/` onto the `gh-pages` branch (optionally mirrored to Cloudflare Pages) and creates a GitHub Release. Secrets/variables are documented at the top of the workflow. Original code is Apache-2.0; bundled bpmn-js stays under the bpmn.io License.

## Architecture

Module layering (each is a Tycho module listed in the root `pom.xml`):

- **`com.bpmnstudio.core`** — the authoritative model. `BpmnDocument` wraps a W3C DOM plus the original file bytes; `toBytes()` returns the original bytes verbatim while not dirty (byte-identical no-op save). All user edits go through `ICommand` implementations on `CommandStack` (`command/`). `XmlSecurity` builds hardened parsers; `XmlPreservationMerger` merges renderer output back into the original DOM so unknown namespaces, extensionElements, comments, CDATA and unrelated DI survive. Validation = `BpmnSchemaValidator` (offline OMG XSD) + `CoreBpmnValidator`.
- **`com.bpmnstudio.runtime.api`** — engine-neutral SPI: `ITargetRuntime`, descriptors (palette, custom task, property), `IQuickFix`, and `RuntimeRegistry`. Runtimes are contributed through the `targetRuntime` extension point (plus several generic extension points in `plugin.xml`). Resolution precedence: file override > project setting > workspace setting > unambiguous auto-detection (highest `detect()` confidence; ties → Generic) > `GenericBpmnRuntime`. Missing/failed runtimes fall back to Generic. `validateAll` layers schema → core → active runtime validators, with runtime failures isolated.
- **`com.bpmnstudio.runtime.{jbpm,flowable,activiti}`** and **`examples/com.bpmnstudio.runtime.sample`** (`AcmeSampleRuntime`, proves third-party extensibility with zero core edits) — the only places engine-specific logic may live. jBPM's `WidParser` is data-only (never executes handlers).
- **`com.bpmnstudio.renderer`** — `SwtBpmnJsRenderer` hosts the bundled bpmn-js page in an SWT `Browser`. Java→JS calls go through `browser.execute("window.BpmnStudioHost.<fn>(...)")` (importXml, selectElement, setMarkers, setReadOnly, setTheme, zoom; strings escaped via `toJsString`). JS→Java events go through the `bpmnStudioBridge` `BrowserFunction` (`notifyHost` in `frontend/src/index.js`). `RendererSecurityPolicy`/`OfflineAssetManager` enforce local-only navigation and CSP; the page's HTML/CSP is generated by `frontend/build.mjs`.
- **`com.bpmnstudio.ui`** — `BpmnStudioEditor` owns the `BpmnDocument` + `CommandStack`; renderer change events become `ApplyGraphicalSyncCommand`, property edits become `SetAttributeCommand`/`RenameIdCommand`/etc. Also markers/quick fixes, batch validation job, preferences/project property page (runtime selection), new-diagram wizard.
- **`tools/bpmn-studio-cli`** — headless `validate` CLI for CI (plain Maven `jar` module outside the Tycho reactor, Java 21, shaded into `bpmn-studio-cli-<ver>.jar`). It reuses `BpmnDocument`/`RuntimeRegistry`/`validateAll` from the installed bundles and discovers runtimes from `plugin.xml` `targetRuntime` extensions, never by hard-coded engine class names. Wired into `build.yml` (smoke run) and `release.yml` (asset).
- **`features/*`** — five independently installable features (core, jbpm, flowable, activiti, sdk); **`repository`** — p2 update site zip + SHA-256 + CycloneDX SBOM.

Design rationale and requirement IDs (FR-xx / NFR-xx referenced in code comments) are in `docs/` (ADR-001 renderer, ADR-002 compatibility baseline, ADR-003 XML preservation & security, `SPEC-VALIDATION.md`, `BPMN-CONFORMANCE-MATRIX.md`).
