# Eclipse Marketplace listing - BPMN Studio

Paste each section into the matching field at marketplace.eclipse.org > Add Content > Solution.
Logo: `docs/marketplace/logo-120.png` (the listing thumbnail), with `logo.svg` / `logo-256.png` as sources.

---

## Name
BPMN Studio

## Short description (teaser)
BPMN 2.0 modeler for Eclipse with Activiti, Flowable and jBPM support: wire Java delegates, listeners, forms, timers and jBPM data mappings without editing XML. Offline bpmn-js canvas, zero-loss XML round-trip.

## Description (body)

**Model BPMN 2.0 processes in Eclipse, wire them to your Java code, and never hand-edit XML again.**

BPMN Studio is a modern graphical BPMN 2.0.2 editor for Eclipse 2025-03 and newer. It works with any engine and adds engine-specific support only when you install it.

**Coming from Activiti Designer, Flowable Designer or the Eclipse BPMN2 Modeler?** Open your existing `.bpmn` files as they are. BPMN Studio detects the engine from the file and keeps every byte it doesn't change, so your diffs only show your edits.

**Activiti and Flowable, without XML**

- **Java wiring in the properties panel.** Set a service task's Java class, delegate expression or expression; browse, create or open the class in the Java editor; add field injection and exception-to-BPMN-error mappings.
- **Listeners.** Execution, task and engine event listeners, with transaction phase and injected fields, in an editable table.
- **User tasks and forms.** Assignee, candidates, due date, priority, form key and form properties.
- **Call activities, multi-instance, async and retries.** Variable in/out mappings, business key, collection and element variable, async before/after and failed-job retry cycles.
- **Built-in task types.** Mail, shell and HTTP tasks with their fields.
- **Data objects.** Typed process variables with initial values, declared in a table on the process.
- **Checked against the engines themselves.** Saved files are parsed by the real Activiti (5.22, 6.0, 9.0) and Flowable (6.0, 8.0) XML converters in the build. Validation warns about engine pitfalls such as listener events a release ignores, with one-click fixes.

**jBPM, without XML**

- **Data inputs and outputs.** Map task and call activity parameters to process variables or constants in a table. A variable you name that does not exist yet is declared for you, with its type.
- **Process variables.** Declare them on the process with their types; expressions and mappings suggest them by name.
- **Custom tasks from `.wid` files** appear in the palette and arrive with their parameters and results already set up.
- **Checked against the engine itself.** Generated mappings are executed by jBPM 7.74 in the build.

**Highlights**

- **Zero-loss XML round-trip.** Opening and saving an unchanged file keeps it byte-for-byte identical. Edits change only the lines they touch and preserve vendor namespaces, QName prefixes, `extensionElements`, CDATA sections, comments and unrelated diagram shapes.
- **Fully offline canvas.** A bundled bpmn-js diagram editor runs inside Eclipse with a strict content-security policy and local-only navigation. No network access is needed to model.
- **Secure by default.** DTDs and external entities are disabled, XML size and nesting depth are bounded, and scripts, expressions or `.wid` handlers are never executed while you model.
- **Layered validation.** Offline OMG BPMN 2.0.2 schema checks, core modeling rules and runtime-specific rules show up as Eclipse problem markers, with quick fixes where available.
- **Feedback while you type.** Timer fields preview cron and ISO-8601 values in plain words ("Every day at 02:00"), conditions are checked as you write them, and each element's problems appear at the top of its properties with one-click fixes.
- **Gateways made clear.** Edit every outgoing branch condition from the gateway itself, and get warned when a default flow has a condition the engine will ignore.
- **Expression editor.** Fields that take an expression open an editor with highlighting, the variables available at that element and snippets; Ctrl+Space suggests variables in place.
- **Help on every field.** Hover a label for what it means, or press Ctrl+F1 for examples. A full field reference is in the online user guide.
- **Forgiving with broken files.** A file that is not valid XML opens in a recovery view that points at the bad line instead of failing.
- **Undo/redo for every edit**, a highlighted XML source view with line numbers, an outline, SVG/PNG export, and a canvas that follows your Eclipse light or dark theme.
- **CI validation.** A command-line validator runs the same checks in your build pipeline.

**Pick your runtime (each one is optional)**

- **Core Modeler.** Works on its own with the built-in Generic BPMN 2.0 profile.
- **Activiti** (5.x to 9.x) and **Flowable** (6.x to 8.x) profiles, sharing one editor.
- **jBPM 7.74.1.Final.** Drools namespaces, human tasks, data-only `.wid` work-item definitions, KIE validation and quick fixes.
- **Runtime Extension SDK.** Extension points and a sample runtime for adding your own engine profile without changing the core.

The runtime is picked per file: a file override, project setting or workspace setting wins; otherwise it is auto-detected from the file's content, with Generic BPMN 2.0 as the fallback.

**Requirements:** Eclipse 2025-03 or newer (tested through 2026-09) on Java 21, on Windows, Linux or macOS.

**Getting started:** after installing, use *File > New > Other... > BPMN Studio > BPMN 2.0 Diagram*. The wizard sets the file up for the engine you choose. Or open any existing `.bpmn` / `.bpmn2` file.

Open source under the Apache License 2.0. The bundled bpmn-js is used under the bpmn.io License, and its watermark is kept visible. Releases are PGP-signed.

---

## Other fields

| Field | Value |
|---|---|
| Categories | Modeling; Editor; Business Process Management (or the closest offered) |
| Tags | bpmn, bpmn2, bpmn-js, process modeling, workflow, activiti, flowable, jbpm, activiti designer, bpmn2 modeler |
| License | Apache 2.0 |
| Status | Production/Stable |
| Organization | BPMN Studio Contributors |
| Website / source | https://github.com/amravip/bpmn-studio |
| Support URL | https://github.com/amravip/bpmn-studio/issues |
| Update site URL | https://amravip.github.io/bpmn-studio/updates/latest/ |
| Features | `com.bpmnstudio.feature.core` (required); `com.bpmnstudio.feature.jbpm`, `com.bpmnstudio.feature.flowable`, `com.bpmnstudio.feature.activiti`, `com.bpmnstudio.feature.sdk` (optional) |
| Eclipse releases | 2025-03, 2025-06, 2025-09, 2025-12, 2026-03, 2026-06, 2026-09 |
| Platforms | Windows, Linux, macOS |
| Minimum Java | 21 |
| Screenshots | In `docs/marketplace/screenshots/`, 1888x1216, light theme, taken from `examples/diagrams` only: `01-flowable-service-task.png` (a Flowable Java class service task with field injection in the properties panel); `02-validation-quick-fix.png` (a condition without `${}` flagged on the canvas and in the panel, with the one-click "Wrap in ${...}" fix); `03-new-diagram-wizard.png` (the New Diagram wizard with the Flowable runtime chosen). Never use customer files. |
