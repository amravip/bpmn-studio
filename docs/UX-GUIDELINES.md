# BPMN Studio UX Guidelines

BPMN Studio aims to feel like a native part of Eclipse that is as polished as the best
editors in the platform (Java editor, Plug-in Manifest editor, EGit staging view). Every UI
change is checked against this page and verified with a screenshot of the running editor.

## 1. Principles

1. **Native first.** Use JFace/Eclipse Forms, platform commands, handlers, key bindings,
   the Properties view and the Problems view. Build a custom widget only when the platform
   has none.
2. **The diagram is the hero.** The canvas gets the most space. Chrome around it stays
   quiet: one icon toolbar, a small status area, no stacked rows of text buttons.
3. **Never lose the user's place.** No flicker, no focus loss, no scroll jump, no viewport
   reset after an edit. Update what changed; do not rebuild whole panels.
4. **Explain, don't just reject.** Errors appear next to the field that caused them, in
   plain language, with a fix when one exists (quick fix, "Create...", "Browse...").
5. **No XML required for common tasks.** If developers regularly open the XML Source tab to
   do something (timers, listeners, delegate classes, scripts, data mappings), the
   properties UI is missing a feature.
6. **Keyboard complete.** Every action is reachable without the mouse and has a sensible
   tab order. Shortcuts follow Eclipse conventions.

## 2. Visual rules

| Topic | Rule |
|---|---|
| Toolbar | `ToolBar`/`ToolItem` with 16 px icons and tooltips (`Validate (Ctrl+Shift+V)`), grouped with separators: edit, view, layout, export. Text only on the runtime selector. |
| Icons | PNG 16x16 plus `@2x` 32x32 for HiDPI, Eclipse icon style (flat, 1 px outline). Disabled variants come from `ImageDescriptor.createWithFlags(DISABLED)`. Element icons match bpmn-js shapes. |
| Sections | Eclipse Forms `Section` with `TWISTIE | TITLE_BAR`, title in the form title color. Expansion state is remembered per section id. Rarely used sections (loop, multi-instance) start collapsed. |
| Layout | Two columns, as in the PDE manifest editor: left-aligned labels with one shared width across the panel, then fields that fill the rest. Use `GridDataFactory`/`GridLayoutFactory` with standard dialog margins. |
| Header | Element icon + name (bold) + type in secondary text, e.g. **Review order** (User Task). The ID is shown and editable below, not in the header. |
| Text | Sentence case for labels ("Due date"), title case for section titles ("Timer Definition"), no trailing colons in section titles. Use "..." for actions that open a dialog. |
| Fonts | Expressions, scripts, class names and IDs use `JFaceResources.TEXT_FONT`. Everything else uses the dialog font. |
| Colors | Never hard-code colors. Use `JFaceResources.getColorRegistry()`, the form toolkit and CSS-themable widgets so the dark theme just works. |
| Empty states | When nothing is selected, show the process properties. A truly empty panel shows a short hint, not "No element selected." |

## 3. Interaction rules

- **Edits commit on focus-out or Enter**, never on every keystroke. Esc restores the value.
  Multi-line fields commit on focus-out or Ctrl+Enter.
- **One edit = one undo step.** Undo/Redo use the platform `IUndoContext` and the standard
  Edit menu and Ctrl+Z/Ctrl+Y. No private Undo/Redo buttons.
- **In-place refresh.** After a command, refresh field values from the model. Rebuild
  sections only when the set of sections changes (e.g. the element type changed).
- **Selection sync** in all directions: between the canvas, the properties panel, the Outline and the Problems view
  (double-click a marker selects and reveals the element).
- **Inline validation.** `ControlDecoration` with error/warning images on the offending
  field, plus a summary in the section title. Messages match the Problems view.
- **Assist content.** Field-level `ContentProposalAdapter` (Ctrl+Space) for references,
  known expression variables and engine class names. Placeholders (`setMessage`) show the
  expected format, e.g. `PT15M` or `R3/PT10H`.
- **Helpers for hard formats.** ISO-8601 durations, dates and cycles get a "..." helper
  dialog with a human-readable preview ("every 10 hours, 3 times").
- **Large text.** Scripts and long expressions get an "Edit..." dialog with a monospace,
  resizable editor; the inline field shows the first line.
- **Field help.** Every field and table column has a tooltip on its label (or column header)
  with its help text, and a Ctrl+F1 shortcut that opens the same text in a popup. There is no
  information icon next to the label; the help is documented in the field reference
  (`docs/user-guide/fields/`). The popup is
  a light, theme-aware shell: bold field name, help text, and examples in monospace.
  Backtick spans in the help text render as monospace. Help text is at least 40
  characters, and expression fields end with an `Example:`.
- **Expressions.** A field that takes an expression is flagged in the property model
  (`TextHints.expression`). It shows a `${}` marker and an "Edit..." button
  (Ctrl+Space), which opens the expression editor. Its variables come from
  `ITargetRuntime.getExpressionVariables`. The editor's OK applies one undoable command.
- **Status, not dialogs.** Successful actions report in the status area or the Eclipse
  status line. Modal dialogs are only for choices and real errors.
- **Read-only files** show a banner ("This file is read-only") and disable inputs; they
  never fail silently on edit.

## 4. Theme and platform

- Follow the Eclipse theme automatically (light/dark) and push it to the canvas via
  `setTheme`; no separate theme toggle unless the user overrides it.
- Respect system zoom/HiDPI: no fixed pixel sizes except icon sizes; measure text for
  label widths.
- Work on Windows (Edge WebView2), Linux (WebKitGTK) and macOS (WebKit).
- Never cover or hide the bpmn.io watermark (AGENTS.md).

## 5. Accessibility

- Every control has an accessible name (its label, or `getAccessible().addAccessibleListener`
  for icon-only buttons).
- Contrast meets WCAG AA in both themes.
- Do not convey state by color alone: decorations have an icon and a message.

## 6. Definition of done for UI changes

1. Follows sections 1 to 5, or the exception is written in the PR description.
2. Screenshots in light and dark theme, at 100% and 200% zoom, taken from the running
   editor and attached to the PR.
3. Keyboard-only walkthrough of the changed flow.
4. Undo/redo checked for every new edit path.
5. Automated tests cover the command layer (`tests/com.bpmnstudio.tests`).
6. Every new field or table column has help (section 3, Field help). `PropertyFieldHelpTest`
   fails when a field of any runtime has no help or an expression field has no example.
   `FieldReferenceDocTest` fails when the field reference pages in `docs/user-guide/fields/` are
   out of date; regenerate them with the environment variable `BPMNSTUDIO_UPDATE_FIELD_DOCS=true` (see `docs/user-guide/fields/README.md`).
