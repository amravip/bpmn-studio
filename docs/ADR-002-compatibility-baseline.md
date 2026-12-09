# ADR-002: Platform, Toolchain, and Engine Compatibility Baseline

**Status:** Accepted  
**Date:** 2026-12-08 (engine ranges updated 2026-12-09 to match the engine compatibility tests)  
**Spec Reference:** Section 7.1, FR-09, NFR-05, Section 10

## Pinned Baseline Matrix

| Component | Pinned Version | Rationale |
|---|---|---|
| Eclipse Target Platform | **Eclipse 2025-03** (`https://download.eclipse.org/releases/2025-03`) | Baseline target platform supporting **Eclipse 2025-03 through latest (including Eclipse 2025-06, 2025-09, 2025-12, 2026-03, 2026-06+)**. All Eclipse Platform/UI/Resources/JDT bundle dependencies use open upper bounds to guarantee forward compatibility across 2025 to 2026+ releases. |
| OSGi BREE | **`JavaSE-21`** | Matches OMG/Eclipse 2025+ requirement and specification Section 7.1 / NFR-05. Verified against Java 21 (including Eclipse 2026-06 bundled JustJ OpenJDK 21.0.11). |
| Build System | **Apache Maven 3.9.9 + Eclipse Tycho 4.0.13** | Mature OSGi/PDE/p2 build lifecycle with full Java 21 and Eclipse 2025+ support. |
| Embedded Renderer | **`bpmn-js` 17.11.1** (bundled offline via `esbuild`) | Stable BPMN 2.0.2 modeling engine with pinned `package-lock.json` and preserved `bpmn.io` watermark. |
| jBPM Reference Baseline | **jBPM `7.74.1.Final`** | Final release of the jBPM 7.x series; namespaces `http://www.jboss.org/drools` and `http://www.bpsim.org/schemas/1.0`. |
| Flowable Baseline | **Flowable `6.x` to `8.x`** | Namespace `http://flowable.org/bpmn`. Saved files are parsed by the real `BpmnXMLConverter` of Flowable 6.0.0 and 8.0.0 (`tests/com.bpmnstudio.engine.compat`). |
| Activiti Baseline | **Activiti `5.x` to `9.x`** | Namespace `http://activiti.org/bpmn`. Saved files are parsed by the real `BpmnXMLConverter` of Activiti 5.22.0, 6.0.0 and 9.0.0. |
| Primary Verified OS | **Windows 11 x64** | First-tier target per NFR-05; Linux x64 and macOS ARM64 target environments defined in Tycho configuration for cross-platform p2 packaging. |

## Upgrading to Java 21 / Newer Eclipse Targets

To target Eclipse 2024-12+ exclusively with Java 21:
1. Update `releng/target-platform/com.bpmnstudio.target.target` repository URL to `https://download.eclipse.org/releases/2024-12`.
2. Update `Bundle-RequiredExecutionEnvironment` to `JavaSE-21` and `maven.compiler.release` to `21`.
3. Build with JDK 21+.
