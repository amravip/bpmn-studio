# ADR-001: Diagram Renderer Architecture Decision

**Status:** Accepted  
**Date:** 2026-12-08  
**Spec Reference:** Section 7.1, FR-02, FR-04, NFR-07, NFR-08, NFR-10

## Context

BPMN Studio for Eclipse requires a graphical BPMN 2.0 modeling canvas integrated into the Eclipse IDE. Two candidate rendering architectures were evaluated per Section 7.1:

1. **Embedded `bpmn-js` in SWT Browser** with a restricted local Java/JavaScript bridge.
2. **Native Eclipse Graphiti / EMF** (or GEF/Sirius).

## Evaluation Matrix

| Criterion | Option 1: Embedded `bpmn-js` + Authoritative Core DOM | Option 2: Native Graphiti / EMF |
|---|---|---|
| BPMN 2.0.2 visual notation fidelity | High out-of-the-box (tasks, events, gateways, pools/lanes, subprocesses, markers, edge routing, SVG export) | Requires re-implementing/maintaining thousands of lines of custom Draw2D/Graphiti shapes |
| Modern maintenance & ecosystem | Actively maintained (`bpmn-io/bpmn-js`), modern UX, crisp SVG/high-DPI rendering, dark-theme CSS support | Legacy Graphiti/BPMN2 Modeler codebase has stalled maintenance and heavy EMF boilerplate |
| Offline support (NFR-07) | Full — JS/CSS/fonts bundled locally inside `com.bpmnstudio.renderer` via npm/esbuild | Full |
| XML round-trip fidelity (FR-04) | Insufficient with `bpmn-js` alone; **Fully solved** by keeping authoritative W3C DOM in `com.bpmnstudio.core` + `XmlPreservationMerger` | Good with custom EMF resource, high complexity for arbitrary vendor extensions |
| Performance (NFR-01) | Fast SVG canvas for 100-500 nodes; lazy-loaded per editor | Fast for small models; older SWT/Draw2D rendering degrades on high-DPI |
| Security (NFR-08) | Requires strict navigation blocking (`LocationListener`), local-only bundle assets, sanitized SVG/labels, narrow `BrowserFunction` API | Native SWT |
| Licensing (NFR-10) | `bpmn.io` License requires preserving the visible `bpmn.io` watermark; compatible alongside Apache-2.0 project code and EPL-2.0 Eclipse platform plug-ins | Apache-2.0 |
| Platform risk | Requires native SWT Browser backend (Edge WebView2 on Windows, WebKitGTK on Linux, WKWebView on macOS) | Native SWT |

## Decision

Select **Option 1: Hybrid Authoritative Core DOM + Embedded Offline `bpmn-js` Renderer**:

1. `com.bpmnstudio.core` owns the single authoritative semantic model (`BpmnDocument` backed by a security-hardened W3C DOM) and original file bytes.
2. `com.bpmnstudio.renderer` embeds a locally bundled `bpmn-js` modeler inside an SWT `Browser` (`SWT.NONE`, automatically selecting WebView2 on Windows 11, WebKitGTK on Linux, WKWebView on macOS) behind the renderer-agnostic `IBpmnRenderer` interface.
3. All `bpmn-js` assets are compiled at build time into `plugins/com.bpmnstudio.renderer/web/dist/` using pinned npm packages and `esbuild`; zero CDN/network requests occur at runtime.
4. The `bpmn.io` watermark is preserved visibly and unobstructed in compliance with the `bpmn.io` License.
5. `XmlPreservationMerger` reconciles `bpmn-js` graphical edits back into the authoritative DOM so comments, CDATA, unregistered vendor namespaces, extension subtrees, and non-process elements (such as Choreography) are never dropped.

## Consequences

- Core model, validation, commands, and runtime SPI remain 100% decoupled from `bpmn-js` and can swap renderers if ever needed.
- Windows x64 (WebView2 built into Windows 11) is immediately supported; Linux requires WebKitGTK and macOS uses WKWebView (documented in platform prerequisites).
