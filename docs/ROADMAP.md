# BPMN Studio Roadmap

Status as of 2026-12-09 (v1.1.0). Priorities come from a feature comparison with the
Eclipse BPMN2 Modeler (Graphiti/EMF based, last release line 1.5.x) and from what
developers need day to day.

Done in 1.1: Activiti/Flowable engine wiring in the properties panel (priority 1b), the headless
`bpmn-studio-cli` validator (priority 4), inline field validation with quick fixes (U4, part of U6:
timer previews), canvas Ctrl+Z/Ctrl+Y routed to the editor's undo stack, and a canvas theme that follows
the Eclipse theme (U7, theme part).

## Where BPMN Studio already leads

- **Zero-loss XML**: unchanged files stay byte-identical; comments, CDATA and vendor
  extensions survive edits. BPMN2 Modeler re-serializes through EMF.
- **Current Eclipse**: 2025-03 through 2026-09+ on Java 21+.
- **bpmn-js editing**: context pad, replace menu, snapping, sub-process drill-down, search.
- **Layered validation** (XSD, core rules, runtime rules) with markers and quick fixes.
- **Security hardening**, offline rendering, PGP-signed releases.
- Generate/Repair DI, SVG/PNG export, dark theme.

## Gaps compared with BPMN2 Modeler

| Area | BPMN2 Modeler | BPMN Studio today |
|---|---|---|
| Properties editing | Full tabbed Properties view for every BPMN attribute | ID, name, documentation, flow condition, runtime-specific fields |
| Global definitions | Editors for messages, signals, errors, escalations, item definitions, interfaces | XML only |
| Data mapping | Data input/output association dialogs | XML only |
| Diagram types | Process, collaboration, choreography, conversation; multiple diagram pages | Process and collaboration; choreography/conversation preserved only |
| Appearance | Per-element colors and fonts, routing styles | Light/dark theme |
| Palette profiles | Per-runtime tool profiles, show/hide elements | Fixed palette plus runtime custom tasks |
| Interface import | WSDL, XSD, Java interfaces | None |
| Eclipse integration | Standard Properties view, platform undo, outline thumbnail | Own properties panel, own undo buttons, tree outline |

## Priorities

1. **Complete properties editing** - event definitions (timer, message, signal, error,
   escalation, conditional, link), multi-instance and loop settings, call activity target
   with a workspace process picker, script editing, data inputs/outputs, and editors for
   global messages, signals, errors and escalations. *(In progress.)*

   **1b. Engine wiring in the properties panel.** *Engine half: done.* The shared Activiti/Flowable
   family bundle (`com.bpmnstudio.runtime.activitifamily`) provides the sections, validators, quick fixes
   (including conversion between `activiti:` and `flowable:` extensions) and built-in task types for both
   runtimes, covering the rows marked *yes* in `docs/ENGINE-EXTENSIONS.md`. Nested XML (listeners, field
   injection, form properties, call activity mappings, error mapping) is edited through the core `TableField`
   and `ClassField` API. Remaining work: the panel's table dialogs and class pickers in
   `com.bpmnstudio.ui`, which another worktree owns.
2. **Code navigation** - Ctrl+click from engine class/delegate/handler attributes to Java
   types, classpath validation, and a quick fix that generates a delegate/handler stub.
3. **Visual diff in Eclipse Compare** - graphical comparison of two `.bpmn` revisions.
4. **CLI / Maven validation for CI** - package the existing validators so pipelines fail
   on broken processes.
5. **Configurable lint rules** - bpmnlint with a project `.bpmnlintrc`.
6. **Token simulation** - step through a process to check paths without deploying.
7. **Workspace features** - find references, cross-file rename, Open Process dialog,
   call-activity target validation.
8. **Engine tooling (runtime bundles only)** - generate JUnit process tests; optional
   deploy to Flowable REST / KIE server.
9. **Quality of life** - minimap, color picker (reading existing BPMN2 Modeler / bpmn.io
   colors), full auto-layout, documentation export to HTML/Markdown.
10. **Platform integration** - Eclipse undo history and key bindings instead of custom
    Undo/Redo buttons.

Recommended order: 1, 2 and 4 first.

## UX overhaul (cross-cutting)

Every UI change follows [UX-GUIDELINES.md](UX-GUIDELINES.md). Planned work, in order:

| # | Change | Replaces today |
|---|---|---|
| U1 | Icon toolbar (`ToolBar` + HiDPI icons, tooltips with shortcuts, grouped) | Row of text buttons: Validate, Undo, Redo, Fit, Generate/Repair DI, Export SVG, Export PNG |
| U2 | Eclipse Forms properties panel: element header with icon, collapsible sections with remembered state, two-column layout, monospace expression fields | `Element: userTask [Generic]` label and plain SWT Groups |
| U3 | In-place refresh after edits (update values, rebuild only when sections change) | Full panel rebuild on every change (flicker, lost focus/scroll) |
| U4 | Inline validation (`ControlDecoration`) + Problems double-click selects element | Errors only in the status label and Problems view |
| U5 | Platform undo/redo and key bindings (Ctrl+Z/Y, Edit menu, `IUndoContext`) | Custom Undo/Redo buttons |
| U6 | Helpers: ISO-8601 timer dialog with preview, script/expression editor dialog, content assist | Raw text fields |
| U7 | Automatic Eclipse dark-theme sync *(done in 1.1)*; outline icons and selection linking | Text-only outline |
| U8 | Wizard polish: template gallery with previews, runtime choice up front | Plain form wizard |

U1 to U3 come first because they change what users see in every session.
