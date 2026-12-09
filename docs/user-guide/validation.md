# Validation

This page explains the validation layers in BPMN Studio, when they run, how problems are shown in the **Problems** view and on the canvas, how quick fixes work, and the core rules.

## Validation layers

Each file is checked in four layers. Each problem belongs to one layer. A failure in a runtime's own rules is isolated, so it does not stop the other layers.

| Layer | Checks | Source |
|---|---|---|
| **Schema** | The file against the OMG BPMN 2.0.2 XML schema. The schema is bundled, so no network access is needed. | `BpmnSchemaValidator` |
| **Core** | Modeling rules of BPMN 2.0 that apply to every engine: references, flows, events, gateways, timers, and diagram geometry. | `CoreBpmnValidator` |
| **Runtime** | Rules of the active engine profile, such as Activiti and Flowable expressions and listeners, or jBPM settings. A Generic file has no runtime rules. | The active profile |
| **Java references** | Whether the classes named by the file are on the build path of the project and implement the expected interface. | `JavaReferenceValidator` |

Java reference checks run in the background, so the editor stays responsive. Their results are added when they finish, unless the diagram has changed in the meantime.

## When validation runs

Validation runs in the editor when:

- the file is opened,
- a change is made on the canvas, in the properties panel, or in the XML Source tab,
- you undo or redo a change,
- you switch the runtime with the **Runtime** combo,
- the file is saved,
- the file is reloaded after a change on disk,
- you click **Validate** in the toolbar.

Validation does not run as part of an Eclipse build, because BPMN Studio does not register a project builder.

To check many files, select files or folders in the Project Explorer, right-click, and choose **Validate BPMN 2.0 Diagrams**. The check runs as a background job named **Validating BPMN 2.0 Diagrams**, and you can cancel it from the **Progress** view. The job reads the files and never changes them. It records the problems as markers, so they appear in the **Problems** view for every file it checks.

Use the command-line validator to check files in a build pipeline. See [Command-line validator](cli.md).

## Problems view

Each problem is a marker of the type **BPMN Studio Validation Problem**. It appears in the **Problems** view with the severity of the rule:

| Severity | Meaning |
|---|---|
| **Error** | The file is invalid, or an engine would reject it. |
| **Warning** | The file is valid, but an engine would ignore a setting, or the setting probably does not do what you expect. |
| **Info** | A suggestion. For example, a file has no diagram geometry. |

The **Location** column shows the element ID of the problem. Double-click a problem to select its element in the editor. The **Problems** view can be filtered and sorted in the usual Eclipse ways.

The summary at the top right of the editor reads, for example, **2 errors, 1 warning**. Click it to open the **Problems** view.

## Problems in the properties panel

When an element with problems is selected, its problems appear in a strip at the top of the properties panel. The strip is hidden when the element has no problems. Each problem has a quick fix link where one is available.

## Canvas markers

Elements with problems are also marked on the canvas, so you can see where a problem is while you work.

## Quick fixes

A quick fix changes the file to resolve a problem. Quick fixes are available in the **Problems** view and in the properties panel. Use **Preview Quick Fix** to review the change before it is applied.

![Properties panel of a sequence flow with a warning that its condition is not an expression, and the Wrap in ${...} quick fix link under the warning](../marketplace/screenshots/02-validation-quick-fix.png)

The quick fixes provided by BPMN Studio include:

| Quick fix | Problem | Effect |
|---|---|---|
| **Generate missing BPMNDI diagram layout** | `core.di.missingDiagram` | Creates diagram shapes and edges. Process semantics are not changed. |
| **Add default drools:packageName='com.example.process'** | `jbpm.process.missingPackageName` | Adds the attribute and the `drools` namespace declaration. |
| **Wrap in ${...}** | `activiti.condition.notExpression`, `flowable.condition.notExpression` | Wraps a sequence-flow condition in an expression. |
| **Add a line break before the closing tag** | `activiti.multiInstance.compactEndTag` | Adds a line break before the closing tag of the activity. |
| **Convert activiti: extensions to flowable:** and the reverse | `foreignNamespace` | Rewrites the other engine's extensions to the active engine's namespace. |

## Core rules

The core rules apply to every file, whatever the engine profile. The table lists each rule id, its severity, and what it reports.

| Rule id | Severity | Reports |
|---|---|---|
| `core.xml.missingDefinitions` | Error | The file has no `<definitions>` root element. |
| `core.id.duplicate` | Error | Two elements have the same ID. |
| `core.sequenceFlow.unresolvedSource` | Error | A sequence flow refers to a source that does not exist. |
| `core.sequenceFlow.unresolvedTarget` | Error | A sequence flow refers to a target that does not exist. |
| `core.sequenceFlow.crossContainer` | Error | A sequence flow crosses a process or subprocess boundary. Use a message flow between pools. |
| `core.endEvent.outgoingFlow` | Error | An end event has an outgoing sequence flow. |
| `core.startEvent.incomingFlow` | Error | A start event has an incoming sequence flow. |
| `core.messageFlow.unresolvedSource` | Error | A message flow refers to a source that does not exist. |
| `core.messageFlow.unresolvedTarget` | Error | A message flow refers to a target that does not exist. |
| `core.messageFlow.samePool` | Error | A message flow connects elements in the same pool. |
| `core.boundaryEvent.unresolvedAttachment` | Error | A boundary event does not refer to an attached activity. |
| `core.boundaryEvent.invalidHost` | Error | A boundary event is attached to an element that is not an activity. |
| `core.gateway.invalidDefaultFlow` | Error | A gateway's default flow is not one of its outgoing sequence flows. |
| `core.gateway.defaultHasCondition` | Warning | The default flow of a gateway has a condition. The engine ignores it. |
| `core.gateway.conditionIgnored` | Warning | A parallel or event-based gateway has a condition on an outgoing flow. The engine ignores it. |
| `core.gateway.noDefault` | Info | An exclusive gateway has no default flow, and all its outgoing flows have conditions. |
| `core.gateway.missingCondition` | Warning | An exclusive or inclusive gateway has an outgoing flow without a condition that is not the default flow. |
| `core.flowNode.disconnected` | Warning | A flow node in an executable process has no incoming or outgoing sequence flow. |
| `core.di.missingDiagram` | Info | The file has no diagram geometry. Quick fix: **Generate missing BPMNDI diagram layout**. |
| `core.timer.empty` | Warning | A timer event has no timer value. |
| `core.timer.invalid` | Error | A timer value is not a valid date, duration, or cycle. |

Schema problems use the rule ids `core.xsd.schemaViolation`, `core.xsd.warning`, `core.xsd.fatalError`, and `core.xsd.validatorUnavailable`. Their messages come from the XML schema validator. `core.xsd.validatorUnavailable` means the schema check could not run.

## Java reference rules

| Rule id | Severity | Reports |
|---|---|---|
| `java.classNotFound` | Warning | A class named by the file is not on the build path of its project. |
| `java.classWrongSupertype` | Warning | A class named by the file does not implement the interface that the element requires. |

## Engine rules

The runtime rules of each profile are listed in their own pages:

- [Activiti and Flowable](activiti-and-flowable.md#engine-specific-rules), with rule ids such as `activiti.serviceTask.missingImplementation` and `flowable.expression.unbalanced`.
- [jBPM](jbpm.md#validation-rules), with rule ids that start with `jbpm.`.

## See also

- [Editor](editor.md) describes the toolbar, the properties panel, and the **Problems** view integration.
- [Command-line validator](cli.md) runs the same checks in a build pipeline.
- [Known limitations](known-limitations.md) lists current constraints of the validators.
