# Changelog

All notable changes to BPMN Studio for Eclipse are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.2.0] - 2026-12-14

### Added

- Field help on every property field label and table column: the help text is shown as a hover tooltip, and
  Ctrl+F1 opens a help popup with the field name, its help text and monospace examples.
- Field reference in the user guide (`docs/user-guide/fields/`): one page per engine profile (Generic, jBPM,
  Flowable, Activiti) that lists every property field by element type, with its kind, its table columns and its
  help text. The pages are generated from the help text in the source by `FieldReferenceDocTest`, which fails
  when a committed page is out of date.
- Expression editing: fields that take an expression show a `${}` marker and an "Edit..." button (Ctrl+Space).
  The resizable expression editor highlights the expression, lists the variables available at the element
  grouped by source, offers snippets, and applies the result as one undoable command.
- Ctrl+Space content proposals for expression variables in expression fields and table cells.
- `ITargetRuntime.getExpressionVariables(BpmnDocument, String)` and `ITargetRuntime.getConditionLanguages()`,
  both default methods. Activiti, Flowable and jBPM implement them. Condition language fields suggest the
  languages of the active runtime.
- Tests for expression variables, expression flags, condition languages per runtime and help enforcement.
- A file that is not well-formed XML opens in recovery mode instead of failing with a blank "Failed to open" tab.
  The editor shows the parser's message with its line and column, **Show in XML Source** and **Open with Text
  Editor** buttons, and a Problems marker at the error line. Applying valid XML in the XML Source tab shows the
  diagram. Files rejected for security reasons (DOCTYPE, size or nesting limits) show the reason and only their
  source, which is read-only.
- An info bar above the canvas for a process with no diagram layout, or with part of one, with a **Generate
  Layout** button (one undoable step).
- Custom tasks of the active runtime appear in the palette, in their own group. With more than four, one
  **Custom tasks** tool lists them. The palette follows the project's `.wid` resources.
- `ITargetRuntime.getPaletteEntries(String resourceScope)`, a default method that returns the palette entries of one
  project. Existing runtimes need no change.
- The XML Source tab shows line numbers and colours tags, attribute names and values, comments and CDATA, in light
  or dark colours.
- Process variables in every profile: a **Process variables** section on the process (name and type), with the
  same table in the Generic, jBPM, Activiti and Flowable profiles. Expressions and data mappings read them by name.
- Data objects for Activiti and Flowable: a **Data objects** section on the process with name, XSD type and an
  optional initial value. The engine converts the initial value to the type when the process starts.
- jBPM data inputs and outputs for service, user, send, receive and business rule tasks, the generic task and call
  activities. A data input
  maps a process variable, a constant (**Value**) or nothing (**None**); a data output stores its result in a
  process variable. A user task's inputs `TaskName`, `ActorId` and `GroupId` set the human task properties. A call
  activity maps values into the called process and back.
- A **Variable** column in the data input and output tables, with suggestions from the process variables. A name
  that the process does not declare yet is declared with the type of its row, in one undo step.
- A custom task from a `.wid` file gets its parameters as data inputs and outputs, unmapped until you choose a
  mapping.
- `ITargetRuntime.customTaskInitializer(BpmnDocument, String, CustomTaskDescriptor)`, a default method that lets a
  runtime add engine content to a new custom task. The editor runs it in the same undo step as the task's defaults.
  Existing runtimes need no change.
- Validation: a data association whose source or target refers to a missing element or variable is an error in the
  core validator (`core.dataAssociation.danglingReference`). When the missing reference is a process variable (the
  source of a data input or the target of a data output), the error offers the jBPM quick fix **Declare process
  variable '<name>'**, one undo step.

### Changed

- Custom tasks added from the properties panel are placed to the right of the existing shapes, not at a fixed spot
  that could overlap them.
- There is no information icon next to a field label any more. The help is the tooltip on the label and the Ctrl+F1
  popup, and the field reference lists it.

### Fixed

- A process without diagram layout no longer shows the red status message "no diagram to display"; the info bar
  explains it instead.
- The status line message of the editor (for example "Generated 5 missing BPMNDI elements.") is cleared when the
  editor is no longer the active part.

## [1.1.1] - 2026-12-14

### Added

- `ITargetRuntime.getCustomTasks(String resourceScope)` and `forgetProjectResources(String resourceScope)`
  default methods, so a runtime can offer the custom tasks of one project only. Existing runtimes need no change.

### Fixed

- Custom tasks from `.wid` files are limited to the project of the open diagram. Tasks of other projects no
  longer appear in its properties panel.
- A `.wid` file deleted while no BPMN editor was open is dropped the next time a diagram in its project opens.
- The New BPMN Diagram wizard picks its initial target runtime in the same order as the editor: project
  setting, workspace default, last wizard choice, then Generic BPMN.
- The command-line `--runtime` option accepts short names such as `jbpm`, `flowable` and `activiti`, and
  is case-insensitive. An unknown or ambiguous name is still a usage error (exit code 2) that lists the choices.

## [1.1.0] - 2026-12-09

### Added

- Activiti and Flowable engine settings in the properties panel: implementation (class, delegate
  expression, expression, built-in task types), field injection, execution, task and engine event
  listeners, user task, form properties, async, multi-instance, call activity mappings, script,
  timer, terminate, signal throw and error boundary settings. See `docs/ENGINE-EXTENSIONS.md`.
- Property sections contributed by runtimes can use class fields (open, create and browse) and
  table fields with Add, Edit, Remove, Up and Down.
- Property editing for events (timer, message, signal, error, escalation, conditional, link),
  loops, scripts, call activities, gateways, sequence flows, processes and global definitions.
- Headless validator `bpmn-studio-cli` for CI pipelines, with text, JSON and JUnit XML reports.
- Canvas theme preference: match the Eclipse theme, light or dark.
- Warnings for delegate and listener classes that are missing from the build path or do not
  implement the engine interface.
- Inline feedback for timers, conditions, priorities and due dates, and a "Wrap in ${...}" quick fix.
- Warning and one-click line-break fix for the Activiti 9.0 multi-instance parser issue.
- Flowable loan review example diagram in `examples/diagrams/`.
- Engine compatibility tests that parse saved files with the BpmnXMLConverter of Activiti 5.22.0,
  6.0.0 and 9.0.0 and Flowable 6.0.0 and 8.0.0.
- The editor follows changes to `.wid` resources while it is open.
- The new diagram wizard declares the vendor namespaces of the chosen engine and remembers the
  last runtime and template.
- Clicking a label of a sequence flow or event opens the properties of its owner.

### Changed

- Runtime names state the tested ranges: "Activiti 5.x - 9.x" and "Flowable 6.x - 8.x".
- Saving keeps the attribute order, quote style, whitespace and line endings of the source file,
  so edits produce minimal diffs.
- When a file changes on disk, the editor reloads it silently if there are no unsaved edits and
  asks otherwise.
- A duplicate runtime id keeps the first registration and logs a warning.
- A sequence-flow listener with `event="start"` or `event="end"` produces a warning instead of an
  error, because Activiti 5 and Activiti 6 or later run listeners differently.
- Reading elements by BPMN name is faster on large documents (5,000 nodes: 1.7 s to 37 ms).
- Undo and redo on the canvas (Ctrl+Z and Ctrl+Y) use the editor's undo stack.

### Fixed

- Undo after a rename and a save restores a byte-identical file.
- Invalid edits in the XML Source page are no longer overwritten silently. The user chooses
  "Fix XML" or "Discard XML Changes".
- The preservation merger matches extension elements one-to-one and keeps the children of
  elements that have no id.
- Validation badges appear as soon as a diagram opens.
- Flowable error variables are written for error start events as well as boundary events.
- A declared Drools namespace with only designer metadata no longer ties with Activiti settings
  during runtime detection.
- Fit to view keeps the diagram clear of the floating palette.
- A custom task's default properties are applied as one undo step.

### Security

- Exported SVG is sanitized with a DOM-based sanitizer.
- The jBPM `.wid` lexer was hardened.

## [1.0.1] - 2026-12-08

### Security

- Published the release PGP public key in the repository (`releng/signing-key.asc`).

## [1.0.0] - 2026-12-08

### Added

- Initial release of the BPMN 2.0.2 modeler for Eclipse. The diagram canvas is bpmn-js, bundled
  offline and hosted in an SWT browser. Edits are applied to a DOM-backed model that keeps the
  original file bytes, so comments, CDATA sections and vendor extensions survive a save.
- Layered validation (OMG XSD, core BPMN rules and runtime rules) with problem markers.
- jBPM 7.74.1.Final, Flowable and Activiti runtime profiles, and a sample third-party runtime
  that demonstrates the runtime extension API.

[Unreleased]: https://github.com/amravip/bpmn-studio/compare/v1.2.0...HEAD
[1.2.0]: https://github.com/amravip/bpmn-studio/compare/v1.1.1...v1.2.0
[1.1.1]: https://github.com/amravip/bpmn-studio/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/amravip/bpmn-studio/compare/v1.0.1...v1.1.0
[1.0.1]: https://github.com/amravip/bpmn-studio/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/amravip/bpmn-studio/releases/tag/v1.0.0
