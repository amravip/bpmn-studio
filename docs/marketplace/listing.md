# Eclipse Marketplace listing — BPMN Studio

Paste each section into the matching field at marketplace.eclipse.org → Add Content → Solution.
Logo: `logo-120.png` (the listing thumbnail), with `logo.svg` / `logo-256.png` as sources.

---

## Name
BPMN Studio

## Short description (teaser)
Engine-independent BPMN 2.0 graphical modeler for Eclipse. Offline bpmn-js canvas, zero-loss XML round-trip, and optional jBPM, Flowable and Activiti profiles.

## Description (body)

**Model BPMN 2.0 processes in Eclipse without losing a byte of your XML.**

BPMN Studio is a modern graphical BPMN 2.0.2 editor for Eclipse 2025-03 and newer. It works with any engine and adds engine-specific support only when you install it.

**Highlights**

- **Zero-loss XML round-trip.** Opening and saving an unchanged file keeps it byte-for-byte identical. Graphical edits preserve vendor namespaces, QName prefixes, `extensionElements`, CDATA sections, comments and unrelated diagram shapes.
- **Fully offline canvas.** A bundled bpmn-js diagram editor runs inside Eclipse with a strict content-security policy and local-only navigation. No network access is needed to model.
- **Secure by default.** DTDs and external entities are disabled, XML size and nesting depth are bounded, and scripts, expressions or `.wid` handlers are never executed while you model.
- **Layered validation.** Offline OMG BPMN 2.0.2 schema checks, core modeling rules and runtime-specific rules show up as Eclipse problem markers, with quick fixes where available.
- **Undo/redo for every edit**, a source view, an outline, SVG/PNG export, and light and dark themes.

**Pick your runtime (each one is optional)**

- **Core Modeler.** Works on its own with the built-in Generic BPMN 2.0 profile.
- **jBPM 7.74.1.Final.** Drools namespaces, human tasks, data-only `.wid` work-item definitions, KIE validation and quick fixes.
- **Flowable** and **Activiti** profiles.
- **Runtime Extension SDK.** Extension points and a sample runtime for adding your own engine profile without changing the core.

The runtime is picked per file: a file override, project setting or workspace setting wins; otherwise it is auto-detected from the file's content, with Generic BPMN 2.0 as the fallback.

**Requirements:** Eclipse 2025-03 or newer (tested through 2026-06) on Java 21, on Windows, Linux or macOS.

**Getting started:** after installing, use *File → New → Other… → BPMN Studio → BPMN 2.0 Diagram*, or open any `.bpmn` / `.bpmn2` file.

Open source under the Apache License 2.0. The bundled bpmn-js is used under the bpmn.io License, and its watermark is kept visible. Releases are PGP-signed.

---

## Other fields

| Field | Value |
|---|---|
| Categories | Modeling; Editor; Business Process Management (or the closest offered) |
| Tags | bpmn, bpmn2, bpmn-js, process modeling, workflow, jbpm, flowable, activiti |
| License | Apache 2.0 |
| Status | Production/Stable |
| Organization | BPMN Studio Contributors |
| Website / source | https://github.com/amravip/bpmn-studio |
| Support URL | https://github.com/amravip/bpmn-studio/issues |
| Update site URL | https://amravip.github.io/bpmn-studio/updates/latest/ |
| Features | `com.bpmnstudio.feature.core` (required); `com.bpmnstudio.feature.jbpm`, `com.bpmnstudio.feature.flowable`, `com.bpmnstudio.feature.activiti`, `com.bpmnstudio.feature.sdk` (optional) |
| Eclipse releases | 2025-03, 2025-06, 2025-09, 2025-12, 2026-03, 2026-06 |
| Platforms | Windows, Linux, macOS |
| Minimum Java | 21 |
| Screenshots | 1–3 PNGs of a diagram open in the editor (for example the Problems view showing validation markers, and a jBPM profile file) |
