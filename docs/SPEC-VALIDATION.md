# Specification Validation Report - BPMN Studio for Eclipse

**Validated Specification:** BPMN Studio for Eclipse - Product and Technical Requirements (v1.0)  
**Validation Date:** 2026-12-08  
**Verdict:** **VALID WITH CLARIFICATIONS & BASELINE PINNING** - The specification is cohesive, well-prioritized (P0/P1/P2), standards-aligned (OMG BPMN 2.0.2), and free of major internal contradictions. Six concrete technical clarifications and baseline decisions are recorded below to enable deterministic implementation.

---

## 1. Structural & Requirement Integrity Check

| Section | Status | Assessment |
|---|---|---|
| 1. Objective | Valid | Clear separation between engine-independent core and installable runtime extensions; explicit rejection of legacy implementation copying. |
| 2. Product Scope & Priorities | Valid | Clean P0/P1/P2 boundaries; independently installable p2 features (`core`, `jbpm`, `sdk`, `flowable`, `activiti`). |
| 3. Functional Requirements (FR-01..FR-06) | Valid | Thorough workspace, modeling, BPMN element coverage, XML/DI preservation, properties, and layered validation requirements. |
| 4. Runtime Framework (FR-07..FR-08) | Valid | Clear precedence (`file > project > workspace > detection > Generic`), non-destructive profile switching, 11 extension points, and mandatory third-party sample runtime acceptance test. |
| 5. jBPM Extension (FR-09) | Needs Pinning | Requires selecting and pinning an exact jBPM 7.x baseline before implementation. **Resolved:** Pinned to `7.74.1.Final`. |
| 6. Flowable & Activiti Profiles | Valid | Properly scoped to P1 with explicit non-translation and cross-engine extension preservation rules. |
| 7. Architecture & Constraints | Needs Decision | Requires a Phase 0 decision between embedded `bpmn-js` and native Graphiti/EMF, plus pinned Eclipse/JDK baseline. **Resolved:** See ADR-001 and ADR-002. |
| 8. Non-Functional Requirements (NFR-01..NFR-10) | Valid | Concrete measurable targets (NFR-01), security hardening (NFR-08), offline operation (NFR-07), and licensing rules (NFR-10). |
| 9. Testing & Release Acceptance | Valid | 12 testable acceptance criteria covering round-trip fidelity, security, extensibility, and p2 installability. |
| 10. Build, Packaging & Marketplace | Valid | Standard Maven Wrapper + Tycho + `.target` + p2 repository workflow; offline asset bundling enforced. |
| 11-12. Roadmap & Implementation Guidance | Valid | Incremental vertical-slice approach with explicit documentation of blockers and deviations. |

---

## 2. Key Technical Findings & Resolutions

### Finding 1 - Eclipse 2025+ to Latest Compatibility & Java 21 Toolchain
- **Spec Reference:** Section 7.1 & NFR-05 specify Java 21 with a modern Eclipse release; user requirement mandates compatibility from **Eclipse 2025 through latest (Eclipse 2026-06+)**.
- **Validation Observation:** Eclipse 2025-03 through 2026-06+ require **Java 21 (`JavaSE-21`)**. System default `JAVA_HOME` is Temurin JDK 17.0.14, while Eclipse 2026-06 bundles JustJ OpenJDK 21.0.11 (`org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.11`).
- **Resolution:** Pin the Tycho target platform to **Eclipse 2025-03** (`https://download.eclipse.org/releases/2025-03`) with **Tycho 4.0.13** and `Bundle-RequiredExecutionEnvironment: JavaSE-21`. Declare open upper version bounds on Eclipse Platform dependencies (`org.eclipse.core.runtime`, `org.eclipse.ui`, `org.eclipse.core.resources`, `org.eclipse.jface.text`, etc.) so the built p2 repository installs cleanly on **Eclipse 2025-03, 2025-06, 2025-09, 2025-12, 2026-03, 2026-06, and newer releases**. Build with Java 21.

### Finding 2 - `bpmn-js` Cannot Guarantee Zero-Loss XML Preservation Alone
- **Spec Reference:** FR-04 ("Preserve existing semantic elements, vendor attributes, extension elements, documentation, CDATA content, expressions, imports, references, diagram IDs, shapes and waypoints... preserve the original bytes when a file is opened and saved with no changes") and Section 7.1.
- **Validation Observation:** `bpmn-js` (via `bpmn-moddle`) re-serializes XML from its internal JS model, which normalizes formatting, drops XML comments, can lose unregistered vendor namespaces/QName prefixes, and does not graphically author Choreography/Conversation models.
- **Resolution:** Adopt a **Hybrid Authoritative Core DOM + `bpmn-js` Renderer** architecture (ADR-001 & ADR-003):
  - `com.bpmnstudio.core` holds the authoritative W3C DOM (`BpmnDocument`) and original source bytes.
  - No-op saves return the exact original byte array (guaranteed byte-identical).
  - Structural/property edits from Java UI commands mutate the authoritative DOM directly via undoable `ICommand` transactions.
  - Graphical edits from `bpmn-js` pass through a DOM Preservation Merger (`XmlPreservationMerger`) that reconciles semantic/BPMNDI updates while preserving original comments, CDATA sections, unregistered vendor namespaces, extension subtrees, and non-process root elements (e.g., choreography/conversation).
  - Documents containing unsupported structures that cannot be safely round-tripped are flagged read-only or blocked from graphical save with an actionable diagnostic.

### Finding 3 - Licensing Compatibility (`Apache-2.0` + `bpmn.io` License)
- **Spec Reference:** NFR-10.
- **Validation Observation:** `bpmn-js` is licensed under the **bpmn.io License** (MIT-derived with a mandatory non-removable watermark clause), not the project's Apache-2.0 license. The project's original code runs alongside EPL-2.0 Eclipse platform plug-ins.
- **Resolution:** License all original Java/OSGi/TypeScript/CSS code in this repository under **Apache-2.0** (Apache License, Version 2.0; see `LICENSE`). Keep `bpmn-js` intact as a third-party bundled dependency with its `bpmn.io` watermark fully visible and unobstructed (no CSS hiding, resizing, or overlay). Document all third-party licenses in `NOTICE`.
- **Update (2026-12-08):** The project was relicensed from EPL-2.0 to Apache-2.0 (`LICENSE`, `NOTICE`, `pom.xml`, feature `license` entries). The bpmn.io watermark requirement and third-party handling above are unchanged; Eclipse platform and JUnit components remain under EPL-2.0.

### Finding 4 - jBPM 7.x Compatibility Baseline
- **Spec Reference:** FR-09 ("Begin with a documented, pinned jBPM 7.x compatibility baseline; the exact release must be selected and tested before publication").
- **Validation Observation:** `7.74.1.Final` is the final release of the jBPM 7.x line (`org.jbpm:jbpm-bpmn2:7.74.1.Final`). It uses namespaces `http://www.jboss.org/drools` (`drools`/`tns`) and `http://www.bpsim.org/schemas/1.0` (`bpsim`), and standard jBPM `.wid` (Work Item Definition) files in MVEL-like map syntax.
- **Resolution:** Pin jBPM baseline to **`7.74.1.Final`**. Parse `.wid` files with a dedicated pure-Java recursive-descent data parser (`WidParser`) that NEVER executes MVEL/Groovy/Java scripts (strictly complying with FR-09 and NFR-08).

### Finding 5 - SWT Browser Platform Considerations
- **Spec Reference:** Section 7.1, NFR-05, NFR-07, NFR-08.
- **Validation Observation:** SWT `Browser` uses Microsoft Edge WebView2 on Windows 11 (`SWT.EDGE` / default), WebKitGTK on Linux, and WKWebView on macOS.
- **Resolution:** Bundle compiled offline `bpmn-js` JS/CSS/font assets inside `com.bpmnstudio.renderer` (`web/dist/`), extract to a per-session restricted temp directory or serve via inline local asset URI with `LocationListener` blocking all non-local URL navigation, and expose a narrow JSON-RPC `BrowserFunction` bridge (`bpmnStudioBridge`).

### Finding 6 - Scope Phasing & Realistic Delivery Tracking
- **Spec Reference:** Sections 2, 11, 12.
- **Validation Observation:** Full P0 + P1 + P2 compliance represents a multi-milestone Eclipse product. Marking unverified requirements complete violates Section 12.
- **Resolution:** Implement and verify a complete, compiling, tested, p2-packaged vertical slice covering:
  - **Phase 0:** All ADRs, conformance matrix, and spec validation.
  - **Phase 1 (Core P0 + P1 foundations):** Multi-module Tycho build, `com.bpmnstudio.core` (secure XML parser, authoritative DOM, preservation merger, undoable command stack, multi-layer validator, starter templates, layout repair), `com.bpmnstudio.renderer` (bundled offline `bpmn-js` + SWT Browser bridge), `com.bpmnstudio.ui` (MultiPageEditorPart with Diagram + XML Source pages, New BPMN Diagram wizard, Properties view integration, Outline view, Problems view markers, Preferences, resource change handling).
  - **Phase 2 (Runtime SPI & jBPM):** `com.bpmnstudio.runtime.api` (all 11 extension contracts + `.exsd` schemas + precedence resolver + failure isolation), `com.bpmnstudio.runtime.jbpm` (pinned `7.74.1.Final` profile, `.wid` safe parser, variables/human tasks/work items, validator), and `examples/com.bpmnstudio.runtime.sample` (third-party extensibility acceptance proof).
  - **Phase 3 (Additional Profiles & Conformance Tests):** `com.bpmnstudio.runtime.flowable`, `com.bpmnstudio.runtime.activiti`, feature descriptors, categorized p2 update site, security regression tests, preservation tests, and 100/500-node performance benchmarks.
  - **Explicitly Documented Remaining Items:** Live Eclipse GUI SWTBot visual click-through tests (requires interactive display/Eclipse workbench runtime), full BPMN XSD bundled schema files from OMG (to be downloaded/verified with OMG license notice if redistributed), full graphical Choreography/Conversation authoring (P2), and macOS/Linux CI runner verification.
