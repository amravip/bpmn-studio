# BPMN Studio user guide

This guide explains how to install BPMN Studio for Eclipse, model BPMN 2.0 processes with it, wire them to Activiti, Flowable or jBPM, validate them, and run the validator in a build pipeline.

## Pages

| Page | Description |
|---|---|
| [Installation](installation.md) | Requirements, installing from the update site or an offline archive, verifying a release, updating and uninstalling. |
| [Getting started](getting-started.md) | Creating a diagram with the wizard, opening files, a short walkthrough, saving, and how the engine profile of a file is chosen. |
| [Editor](editor.md) | The Diagram and XML Source tabs, the toolbar, the palette, the properties panel, the Outline view, shortcuts, preferences, and zero-loss saving. |
| [Field reference](fields/README.md) | Every property field of each engine profile, by element type, with its kind and help text. Help is also shown as a tooltip and with Ctrl+F1. |
| [Activiti and Flowable](activiti-and-flowable.md) | Service tasks, listeners, user tasks, forms, call activities, multi-instance, asynchronous settings, timers, and the engine-specific rules. |
| [jBPM](jbpm.md) | The jBPM 7.74.1.Final profile: Drools settings, human and built-in tasks, custom tasks from `.wid` files, and its rules. |
| [Validation](validation.md) | The validation layers, when they run, the Problems view, quick fixes, and the core rules. |
| [Command-line validator](cli.md) | The headless `bpmn-studio-cli` validator: options, exit codes, report formats, and CI examples. |
| [Known limitations](known-limitations.md) | Current constraints of BPMN Studio, with workarounds where they exist. |
| [Troubleshooting](troubleshooting.md) | Fixes for a blank canvas, wrong engine detection, engine errors, save problems, the log, and how to report a bug. |

## Start here

1. Install BPMN Studio by following [Installation](installation.md).
2. Create a diagram by following [Getting started](getting-started.md).
3. Learn the controls in [Editor](editor.md).

## Related documentation

- [README](../../README.md) gives a short overview of the project.
- [Runtime extensions](../RUNTIME-EXTENSIONS.md) describes how to write an engine profile.
- [ADR-002 Compatibility baseline](../ADR-002-compatibility-baseline.md) lists the engine versions that are tested.
