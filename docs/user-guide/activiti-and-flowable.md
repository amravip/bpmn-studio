# Activiti and Flowable

This page describes the Activiti and Flowable engine profiles: the settings the properties panel offers for each kind of element, and the engine-specific validation rules with their quick fixes.

## Supported versions

| Profile | Versions | Feature | Namespace |
|---|---|---|---|
| **Activiti 5.x - 9.x** | Activiti 5 through 9 | **BPMN Studio - Activiti Runtime Extension** | `http://activiti.org/bpmn`, prefix `activiti:` |
| **Flowable 6.x - 8.x** | Flowable 6 through 8 | **BPMN Studio - Flowable Runtime Extension** | `http://flowable.org/bpmn`, prefix `flowable:` |

Saved files are checked against the XML converters of the real engines. The test suite parses files written by BPMN Studio with the Activiti 5.22, 6.0 and 9.0 converters, and the Flowable 6.0 and 8.0 converters. See [ADR-002 Compatibility baseline](../ADR-002-compatibility-baseline.md).

When a file declares an Activiti or Flowable namespace, BPMN Studio selects the matching profile automatically. New diagrams created with the wizard declare the namespace of the chosen engine and use the engine's target namespace, `http://www.activiti.org/processdef` for Activiti or `http://www.flowable.org/processdef` for Flowable.

![A Flowable service task wired to a Java class, with field injection in the properties panel](../marketplace/screenshots/01-flowable-service-task.png)

## Service tasks

The **Implementation** section sets how a service task runs.

### Implementation type

The **Implementation type** combo sets one of the following. Switching the type clears the other implementation attributes.

| Type | Available in | Setting |
|---|---|---|
| **Not set** | Both | No implementation. Validation warns about it. |
| **Java class** | Both | **Java class** must implement the engine's `JavaDelegate`. |
| **Delegate expression** | Both | A bean expression, for example `${myDelegate}`. |
| **Expression** | Both | A value or method expression delimited by `${...}` or `#{...}`. |
| **Mail** | Both | A mail task with its own section. |
| **Shell** | Both | A shell task with its own section. |
| **Camel** | Both | Camel integration. |
| **Mule** | Both | Mule integration. |
| **HTTP** | Flowable | An HTTP task with its own section. |
| **External worker** | Flowable | **Topic** for the external worker. |
| **DMN** | Flowable | A DMN decision task. |
| **Send event** | Flowable | A send event task. |
| **Case** | Flowable | A case task. |

The **Result variable**, **Skip expression** and related options are available for all implementation types. Options that exist only in Flowable, such as **Triggerable**, are shown only for Flowable files. Attributes that belong to the other engine are reported as warnings. See [Engine-specific rules](#engine-specific-rules).

### Java classes

For a **Java class** setting, the field is a class name. Use the controls next to it:

- Click the field's link label to open the class in the Java editor. If the class does not exist in the Java projects, the link creates it, with a suggested name based on the element and the engine's delegate interface.
- Click **Browse...** to pick a class from the Java projects in the workspace.

These actions need a Java project in the workspace. The Java development tools must be installed. Without them, the panel explains why the actions are unavailable.

### Field injection

The **Field injection** section lists fields injected into the delegate, the Java class, the delegate expression, or a built-in task. Each row has a **Name**, a **Kind** (**String** or **Expression**), and a **Value**. Engines inject fields into delegates, which are Java classes, delegate expressions and built-in tasks, but not into plain expressions.

## Built-in tasks

Mail, shell and HTTP tasks each have a section with the fields of that task type. Boolean engine flags are shown as checkboxes. Expression values stay editable as text.

## Exception mapping

The **Exception mapping** section, on a service task, maps Java exception classes to BPMN error codes. Each row names the exception class and the error code. You can choose to map subclasses of the exception as well.

## Listeners

| Section | Applies to | Notes |
|---|---|---|
| **Execution listeners** | Activities, events, sequence flows, and the process | Listeners run in the order they are listed. Each row has an **Event** and an implementation, which can be a class, an expression, a delegate expression, or a script. |
| **Task listeners** | User tasks | Events are **create**, **assignment**, **complete** and **delete**. |
| **Engine event listeners** | The process | Each row has **Events** (comma-separated engine events, for example `TASK_CREATED`), **Entity type**, and an implementation, which can be a class, a delegate expression, or a throw event. |

A listener needs an implementation. A sequence-flow listener must use the event **take**. See [Engine-specific rules](#engine-specific-rules).

## User tasks

The **User task** section holds:

- **Assignee**, which supports expressions.
- **Candidate users** and **Candidate groups**, as comma-separated lists.
- **Owner**, **Priority** (an integer), **Category**, and **Form key**.
- **Due date**, as a date, an ISO-8601 timestamp, or a duration such as `PT30M`. The **Business calendar** setting applies to due dates.
- **Skip expression**, which skips the task when it is true.
- **Task id variable** and **Task completer variable**, which receive the values at run time.
- **Form field validation**, which validates the form fields when the task is completed.

## Form properties

The **Form properties** section lists the form fields of a start event or a user task. Each row has a **Form property id**, a type (for example **String**, **Boolean**, **Date**, **Long**, **Double**, or **Enum**), and the settings **Readable**, **Required**, and an editable-in-the-form flag, with an optional default value. An **Enum** property needs at least one value. A start event also has **Initiator variable** and **Form key**.

## Process starters

A process has the **Process starters** section, with **Candidate starter users** and **Candidate starter groups**.

## Data objects

The process has a **Data objects** section that declares the data objects of the process. Each row has these columns:

- **Name** is the identifier that expressions use to read and write the data object, for example `order`. Use a plain identifier.
- **Type** takes an XSD type. Pick a suggestion from the list, and BPMN Studio stores the matching XSD type, for example String becomes `xsd:string`.
- **Initial value** is optional. It is written as text, and the engine converts it to the type of the data object when the process starts. Leave it blank to start without a value. Example: `ACME-1` for a data object of type String.

Data objects are listed with the process variables in the expression editor, under their own group. See [Expressions](#expressions).

## Call activities

A call activity has a **Called instance** section, with the called element and its type (look up by key or by id, or in the same deployment), the business key, and the process instance name. It also has these mapping tables:

- **Input mappings** pass values into the called process. Each mapping needs a target.
- **Output mappings** return values from the called process. Each mapping needs a target.

A mapping can set either **source** or **sourceExpression**, but not both.

## Multi-instance

The **Multi-instance** section holds **Collection** (an expression such as `${items}`), **Element variable**, and **Element index variable**. A warning is shown when an element variable is set without a collection.

## Asynchronous behaviour and retries

The **Asynchronous continuation** section applies to activities and events:

- **Asynchronous** leaves the activity in a job that runs later.
- **Exclusive** runs jobs for one process instance one at a time.
- **Async leave** and **Async leave exclusive** control the job that leaves the activity.
- **Failed job retry** sets the retry cycle, such as `R5/PT7M`. A blank value removes the setting.

## Timers

Timer events have a **Timer extensions** section, with **Business calendar** and, for cycle timers, **End date**.

The timer value itself is edited in the timer section of the properties panel. As you type, BPMN Studio explains the value in plain words, for example the duration or the cron pattern it describes, and reports values that cannot be read as a date, a duration or a cycle. The same explanation is used for every engine profile.

## Terminate and signal events

A terminate end event has a **Terminate** section, with **Terminate all** and **Terminate multi-instance**. An intermediate throw event with a signal definition has a **Signal throw** section, with **Asynchronous**.

## Script tasks

A script task has a **Script task** section with **Result variable** and **Auto-store variables**.

## Sequence flows and gateways

- A **condition** on a sequence flow must be an expression. Activiti and Flowable evaluate `${...}` expressions only, so plain text such as `amount > 100` is never true. BPMN Studio warns about it and offers the quick fix **Wrap in ${...}**.
- The **Default flow** setting of a gateway names the outgoing sequence flow that is taken when no condition matches. BPMN Studio checks that the default flow belongs to the gateway.
- As you type a condition, the editor shows whether its braces are balanced.

## Expressions

Activiti and Flowable evaluate expressions with JUEL, written as `${...}` or `#{...}`. The expression fields of service tasks, user tasks (assignee, priority, due date, skip expression), multi-instance loops (collection), sequence flow conditions and timers accept an expression. They show the `${}` marker and the **Edit...** button described in the [editor reference](editor.md#properties-panel).

Variables that you can read in an expression depend on the element:

- **Form properties** of the start event or user task, and the **Results** of a service task or script task (`resultVariableName`, `resultVariable`).
- **Start event:** the **initiator** variable, when one is set.
- **Multi-instance:** the element variable and index variable, and the built-ins `nrOfInstances`, `nrOfActiveInstances`, `nrOfCompletedInstances` and `loopCounter`.
- **Engine:** `execution` on flow nodes and sequence flows.
- **Task** (user tasks): `task`. Flowable also offers `taskIdVariableName` and `taskCompleterVariableName` on user tasks.
- **Flowable only:** the process instance id variable of a call activity, and the error variable of an error event.

Variables that are declared in the process (`bpmn:property`) and the data objects are listed as well.

Sequence flow conditions have a **Condition language** field. Leave it blank for JUEL. Press **Ctrl+Space** in the field to choose from `groovy`, `javascript` or `juel`. You can type any other language name.

## Engine-specific rules

The rules below apply to the Activiti and Flowable profiles. Each rule id starts with the engine's prefix, `activiti.` or `flowable.`. Rule ids appear in the **Problems** view and in the properties panel.

| Rule id (suffix) | Severity | Message summary |
|---|---|---|
| `serviceTask.missingImplementation` | Warning | A service task has no `class`, `delegateExpression`, `expression` or `type` attribute. |
| `implementation.multiple` | Error | A task sets more than one implementation. Keep exactly one. |
| `expression.empty` | Error | An `expression` attribute is empty. |
| `expression.malformed` | Warning | An expression attribute does not start with `${` or `#{`. |
| `expression.unbalanced` | Error | An expression has unbalanced braces. |
| `condition.notExpression` | Warning | A sequence-flow condition is not an expression. Quick fix: **Wrap in ${...}**. |
| `formProperty.missingId` | Error | A form property has no id. |
| `formProperty.enumWithoutValues` | Error | An enum form property has no values. |
| `callActivity.mapping.missingTarget` | Error | A call activity input or output mapping has no target. |
| `callActivity.mapping.ambiguousSource` | Error | A mapping sets both `source` and `sourceExpression`. |
| `multiInstance.elementVariableWithoutCollection` | Warning | A multi-instance activity sets an element variable but no collection. |
| `listener.missingImplementation` | Error | A listener has no class, expression, delegate expression or script. |
| `listener.sequenceFlowEvent` | Warning | A sequence-flow listener uses an event other than `take`. Activiti 6 and later and Flowable run such listeners only for `take`. |
| `listener.invalidEvent` | Error | A listener event is not valid for its element. |
| `className.invalid` | Warning | A class name is not a valid Java class name. |
| `flowableOnly` | Warning | An Activiti file uses an attribute that only Flowable supports. Activiti profile only. |
| `multiInstance.compactEndTag` | Warning | An Activiti 9 file ends an activity right after its multi-instance settings. The quick fix **Add a line break before the closing tag** adds a line break. Activiti profile only. |
| `foreignNamespace` | Warning | The file uses the other engine's extensions. Quick fix: **Convert activiti: extensions to flowable:** (or the reverse). |

### Quick fixes

- **Add a line break before the closing tag** (Activiti) inserts a line break after `</multiInstanceLoopCharacteristics>`. Nothing else changes.
- **Wrap in ${...}** puts `${` before a condition and `}` after it. Nothing inside it changes.
- **Convert activiti: extensions to flowable:** (and the reverse) rewrites every element and attribute of the other engine's namespace to the active engine's namespace. Use it when you move a file from one engine to the other.

Quick fixes are available from the **Problems** view and from the problem strip in the properties panel. Use **Preview Quick Fix** to see the change before it is applied.

## See also

- [Editor](editor.md) describes the properties panel and the other editor controls.
- [Validation](validation.md) explains how problems are reported and when they are checked.
- [Getting started](getting-started.md) shows how to choose the engine profile for a file.
- [Known limitations](known-limitations.md) lists current constraints.
