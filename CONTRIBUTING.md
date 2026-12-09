# Contributing to BPMN Studio for Eclipse

Thank you for helping improve BPMN Studio. This page explains how to report problems, how to set up a
development environment, and what a change must satisfy before it is merged.

## Reporting bugs and requesting features

Use the GitHub issue tracker: <https://github.com/amravip/bpmn-studio/issues>

- **Bug reports** should include the BPMN Studio version, the Eclipse version and operating system, the
  runtime profile in use (for example jBPM 7.74.1.Final), and a minimal `.bpmn` file or the steps that
  reproduce the problem. If the problem involves the XML, attach the exact file.
- **Feature requests** should describe the modeling task you want to complete and why the current editor
  does not support it. Check [docs/ROADMAP.md](docs/ROADMAP.md) first; a request may already be planned.
- **Security problems** must not be reported in public issues. See [SECURITY.md](SECURITY.md).

## Development setup

Build prerequisites, the exact build order, the test commands, and how to run the editor from an Eclipse
PDE workspace are in [docs/developer/building.md](docs/developer/building.md). The module layout is in
[docs/developer/architecture.md](docs/developer/architecture.md) and [docs/developer/components.md](docs/developer/components.md).

## Architecture rules

The rules below are binding. They are taken from [AGENTS.md](AGENTS.md). The design rationale is in
[docs/ADR-001-renderer-decision.md](docs/ADR-001-renderer-decision.md),
[docs/ADR-002-compatibility-baseline.md](docs/ADR-002-compatibility-baseline.md) and
[docs/ADR-003-xml-preservation-strategy.md](docs/ADR-003-xml-preservation-strategy.md).

1. **One semantic model.** `com.bpmnstudio.core` owns the BPMN document (`BpmnDocument`) and the undoable
   command stack. Never bypass commands for user edits.
2. **Engine independence.** The core bundles (`com.bpmnstudio.core`, `com.bpmnstudio.renderer`,
   `com.bpmnstudio.ui`, `com.bpmnstudio.runtime.api`) must not contain engine-specific branches. Engine behavior
   belongs in a runtime bundle that implements `com.bpmnstudio.runtime.api`.
3. **Zero-loss XML.** Opening and saving a file without changes must keep its exact bytes. Editing an element
   must keep unknown namespaces, extension elements, namespace bindings, CDATA, comments and unrelated diagram
   interchange data.
4. **Security hardening.** Keep DTDs, external entities and external schema fetching disabled. Keep the XML size
   and depth limits. Never execute scripts, expressions, `.wid` handlers or user classes while modeling or scanning
   workspace files. Restrict embedded browser navigation to trusted local assets, and sanitize exported SVG and labels.
5. **License compliance.** Original code is Apache-2.0. The `bpmn.io` watermark in the bundled bpmn-js must stay
   visible and unobstructed: never remove, hide, resize or cover it.

## Coding conventions

These conventions are visible in the existing code; follow them in new code.

- **Java 21.** The build uses `maven.compiler.release` 21 and `JavaSE-21` as the execution environment. The code
  uses records and `switch` expressions.
- **Commands for every model edit.** Each change to the BPMN document is an `ICommand` executed through
  `CommandStack`, so it can be undone as one step. Examples are in `plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/command/`.
- **Engine logic only in runtime bundles.** Put engine knowledge in `com.bpmnstudio.runtime.*` bundles or in
  `examples/`. Add a new engine by implementing `ITargetRuntime` ([docs/RUNTIME-EXTENSIONS.md](docs/RUNTIME-EXTENSIONS.md)).
- **Tests in `tests/com.bpmnstudio.tests`.** Behavior tests run inside OSGi. Add tests there for new commands,
  validators, runtime behavior and security checks. Engine-specific tests belong in the matching isolated module
  (`tests/com.bpmnstudio.jbpm.integration` or `tests/com.bpmnstudio.engine.compat`).
- **Commit messages.** The history uses a short imperative subject that describes the user-visible change, for
  example `Save BPMN with minimal diffs: keep source attribute order, quotes and whitespace`.
- **Comments.** Reference requirement IDs (FR-xx, NFR-xx) where the code implements a requirement, as the existing code does.

## User interface rules

Every UI change must follow [docs/UX-GUIDELINES.md](docs/UX-GUIDELINES.md). That page defines the native Eclipse
behavior the editor should match, the visual rules, the interaction rules and the definition of done. Attach
screenshots of the running editor in light and dark themes at 100% and 200% scaling, as described in
[releng/qa/README.md](releng/qa/README.md).

## Pull request checklist

Before you request review, confirm that:

- [ ] The full build passes: `./mvnw clean install` after the frontend build (see [docs/developer/building.md](docs/developer/building.md)).
- [ ] The automated tests pass, including the isolated jBPM and engine compatibility suites that your change can affect.
- [ ] New behavior has tests, and security-relevant changes have a regression test.
- [ ] Documentation is updated: user-facing docs, the affected page in `docs/`, and any module `README.md` that describes changed behavior.
- [ ] `CHANGELOG.md` has an entry under `[Unreleased]`.
- [ ] Architecture rules are respected. Engine logic is not in core bundles, and every model edit goes through a command.
- [ ] UI changes meet `docs/UX-GUIDELINES.md`, with screenshots in the pull request description.

Keep a pull request focused on one change. Describe what changed, why, and how you verified it.

## License of contributions

BPMN Studio for Eclipse is licensed under the [Apache License, Version 2.0](LICENSE). Unless you state otherwise,
any contribution you submit is licensed under the same terms. Third-party components, including the bundled
bpmn-js under the bpmn.io License, are listed in [NOTICE](NOTICE). Do not submit code that you do not have the
right to contribute under these terms.
