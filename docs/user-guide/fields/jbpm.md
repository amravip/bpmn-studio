# Field reference: jBPM 7.74.1.Final

> This page is generated from the help text in the source code by `FieldReferenceDocTest`. Do not edit it by hand. Change the help text or the field definition in the source, then regenerate it: see [Regenerating the pages](README.md#regenerating-the-pages).

Every field that BPMN Studio shows for this runtime, grouped by BPMN element type. Each entry gives the kind of the field and its help text. The same help text is shown as a hover tooltip on the field label and in the field help popup (Ctrl+F1). See the [field reference index](README.md) for how expression fields work.

## Contents

- [Process](#process)
- [Start event (none)](#start-event-none)
- [Start event (timer)](#start-event-timer)
- [Start event (message)](#start-event-message)
- [Start event (signal)](#start-event-signal)
- [Start event (conditional)](#start-event-conditional)
- [Intermediate catch event (timer)](#intermediate-catch-event-timer)
- [Intermediate catch event (message)](#intermediate-catch-event-message)
- [Intermediate catch event (signal)](#intermediate-catch-event-signal)
- [Intermediate catch event (conditional)](#intermediate-catch-event-conditional)
- [Intermediate catch event (link)](#intermediate-catch-event-link)
- [Intermediate throw event (link)](#intermediate-throw-event-link)
- [Intermediate throw event (signal)](#intermediate-throw-event-signal)
- [Intermediate throw event (message)](#intermediate-throw-event-message)
- [Intermediate throw event (escalation)](#intermediate-throw-event-escalation)
- [Intermediate throw event (none)](#intermediate-throw-event-none)
- [End event (terminate)](#end-event-terminate)
- [End event (error)](#end-event-error)
- [End event (message)](#end-event-message)
- [End event (signal)](#end-event-signal)
- [End event (escalation)](#end-event-escalation)
- [End event (cancel)](#end-event-cancel)
- [End event (compensation)](#end-event-compensation)
- [End event (none)](#end-event-none)
- [Exclusive gateway](#exclusive-gateway)
- [Inclusive gateway](#inclusive-gateway)
- [Parallel gateway](#parallel-gateway)
- [Event-based gateway](#event-based-gateway)
- [Complex gateway](#complex-gateway)
- [Service task](#service-task)
- [Script task](#script-task)
- [Send task](#send-task)
- [Receive task](#receive-task)
- [User task](#user-task)
- [Manual task](#manual-task)
- [Business rule task](#business-rule-task)
- [Call activity](#call-activity)
- [Task](#task)
- [Subprocess](#subprocess)
- [Event sub-process](#event-sub-process)
- [Start event (error, in event sub-process)](#start-event-error-in-event-sub-process)
- [Boundary event (timer)](#boundary-event-timer)
- [Boundary event (error)](#boundary-event-error)
- [Boundary event (message)](#boundary-event-message)
- [Boundary event (signal)](#boundary-event-signal)
- [Sequence flow](#sequence-flow)

## Process

### Process

#### Executable

**Kind:** Checkbox.

Whether an engine should run this process (written as isExecutable). The XSD has no default, so the value is always written. Engines skip processes that are not executable.

#### Process type

**Kind:** Choice. Allowed values: `None`, `Public`, `Private`.

Public processes take part in a collaboration with other participants, private processes are internal. None leaves the attribute unset. Example: `Private`.

#### Closed

**Kind:** Checkbox.

A closed process does not communicate with other processes, so it has no message flows. Written as isClosed; the default is off.

### Messages

#### Name

**Kind:** Text.

Display name of this message, shown in lists and in the properties of the events that use it. Example: `Order rejected`.

#### Remove

**Kind:** Button.

Removes the item. It is disabled while an element refers to it; its tooltip then names the elements that refer to it.

#### Add message

**Kind:** Button.

Create a new global message.

### Signals

#### Name

**Kind:** Text.

Display name of this signal, shown in lists and in the properties of the events that use it. Example: `Order rejected`.

#### Remove

**Kind:** Button.

Removes the item. It is disabled while an element refers to it; its tooltip then names the elements that refer to it.

#### Add signal

**Kind:** Button.

Create a new global signal.

### Errors

#### Name

**Kind:** Text.

Display name of this error, shown in lists and in the properties of the events that use it. Example: `Order rejected`.

#### Error code

**Kind:** Text.

Code that a throwing event sends and that a catching event matches. Use a short, stable code without spaces. Example: `ORDER_REJECTED`.

#### Remove

**Kind:** Button.

Removes the item. It is disabled while an element refers to it; its tooltip then names the elements that refer to it.

#### Add error

**Kind:** Button.

Create a new global error.

### Escalations

#### Name

**Kind:** Text.

Display name of this escalation, shown in lists and in the properties of the events that use it. Example: `Order rejected`.

#### Escalation code

**Kind:** Text.

Code that a throwing event sends and that a catching event matches. Use a short, stable code without spaces. Example: `ORDER_REJECTED`.

#### Remove

**Kind:** Button.

Removes the item. It is disabled while an element refers to it; its tooltip then names the elements that refer to it.

#### Add escalation

**Kind:** Button.

Create a new global escalation.

### Process variables

#### Process variables

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the process variable. Expressions, conditions and data mappings read and write it by this name, so use a plain identifier. Example: `amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the variable. Pick a suggestion or type a fully qualified class name such as com.acme.Order. Example: `Integer`. |

Variables of the process. Expressions read and write each one by its name, and a profile that supports data mappings can map them to the inputs and outputs of activities. Example: a variable `amount` of type Integer.

### jBPM Process

#### Package Name

**Kind:** Text.

XML attribute: `drools:packageName`.

Default: `com.example.process`.

KIE package that contains this process in the jBPM project (drools:packageName). Use the package name of the project that deploys the process. Example: `com.example.process`.

#### Process Version

**Kind:** Text.

XML attribute: `drools:version`.

Default: `1.0`.

Version label of this process in the jBPM deployment (drools:version). Change it when the process changes, so that revisions can be told apart. Example: `1.1`.

#### Ad-Hoc Process

**Kind:** Checkbox.

XML attribute: `drools:adHoc`.

Default: `false`.

Marks the process as ad hoc (drools:adHoc), so that a user can choose which activities to run instead of following a fixed flow. Written as adHoc; the default is false.

## Start event (none)

This element type has no fields beyond the common fields.

## Start event (timer)

### Timer event

#### Type

**Kind:** Choice. Allowed values: `timeDate` (Date), `timeDuration` (Duration), `timeCycle` (Cycle).

How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle (repeats). Switching the type replaces the timer value. Example: Duration for a reminder two days after a task starts.

#### Expression

**Kind:** Expression.

The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00` (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).

## Start event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

## Start event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

## Start event (conditional)

### Conditional event

#### Condition

**Kind:** Expression (multi-line).

Condition that starts this conditional event: the event fires when the expression becomes true. Use a boolean expression over the process variables. Example: `${order.total > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `http://www.mvel.org/2.0`, `http://www.java.com/java`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

## Intermediate catch event (timer)

### Timer event

#### Type

**Kind:** Choice. Allowed values: `timeDate` (Date), `timeDuration` (Duration), `timeCycle` (Cycle).

How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle (repeats). Switching the type replaces the timer value. Example: Duration for a reminder two days after a task starts.

#### Expression

**Kind:** Expression.

The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00` (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).

## Intermediate catch event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

## Intermediate catch event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

## Intermediate catch event (conditional)

### Conditional event

#### Condition

**Kind:** Expression (multi-line).

Condition that starts this conditional event: the event fires when the expression becomes true. Use a boolean expression over the process variables. Example: `${order.total > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `http://www.mvel.org/2.0`, `http://www.java.com/java`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

## Intermediate catch event (link)

### Link event

#### Link name

**Kind:** Text.

Name shared by a link throw event and its link catch event. A pair of link events connects two places of the same process without a sequence flow. Example: `ToPayment`.

## Intermediate throw event (link)

### Link event

#### Link name

**Kind:** Text.

Name shared by a link throw event and its link catch event. A pair of link events connects two places of the same process without a sequence flow. Example: `ToPayment`.

## Intermediate throw event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

## Intermediate throw event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

## Intermediate throw event (escalation)

### Escalation event

#### Escalation

**Kind:** Reference to an existing `escalation` element, or a new one created from this field.

Escalation that this event throws or catches. Escalation codes are edited in the global Escalations section. Example: `Esc_SlaBreached`.

## Intermediate throw event (none)

This element type has no fields beyond the common fields.

## End event (terminate)

This element type has no fields beyond the common fields.

## End event (error)

### Error event

#### Error

**Kind:** Reference to an existing `error` element, or a new one created from this field.

Error that this event throws or catches. Error codes are edited in the global Errors section. Example: `Err_OrderRejected`.

## End event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

## End event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

## End event (escalation)

### Escalation event

#### Escalation

**Kind:** Reference to an existing `escalation` element, or a new one created from this field.

Escalation that this event throws or catches. Escalation codes are edited in the global Escalations section. Example: `Esc_SlaBreached`.

## End event (cancel)

This element type has no fields beyond the common fields.

## End event (compensation)

This element type has no fields beyond the common fields.

## End event (none)

This element type has no fields beyond the common fields.

## Exclusive gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

#### Default flow

**Kind:** Choice. One of the flows that leave this gateway, or (none).

Outgoing flow that is taken when no other condition is true. Choose one of the flows that leave this gateway, or (none) to have no default. Set a default when a token may match no condition.

### Branches

#### Flow condition

**Kind:** Expression (multi-line), one per outgoing flow.

The condition of an outgoing flow of this gateway. The field is labelled with the target of the flow, and the name of the flow is shown with it when the flow has one. The gateway takes the first flow whose condition is true. Give every flow a condition except the default flow. Example: `${amount > 1000}`.

## Inclusive gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

#### Default flow

**Kind:** Choice. One of the flows that leave this gateway, or (none).

Outgoing flow that is taken when no other condition is true. Choose one of the flows that leave this gateway, or (none) to have no default. Set a default when a token may match no condition.

## Parallel gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

## Event-based gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

#### Instantiate

**Kind:** Checkbox.

When ticked, the event based gateway can start a new process instance: the first event that arrives creates the instance. Use it only at the start of a process. Written as instantiate; the default is off.

#### Event gateway type

**Kind:** Choice. Allowed values: `Exclusive`, `Parallel`.

Exclusive (default): the first event that occurs selects the path and the other events are discarded. Parallel: the gateway waits for all of its events, like a join.

## Complex gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

#### Default flow

**Kind:** Choice. One of the flows that leave this gateway, or (none).

Outgoing flow that is taken when no other condition is true. Choose one of the flows that leave this gateway, or (none) to have no default. Set a default when a token may match no condition.

#### Activation condition

**Kind:** Expression (multi-line).

Expression evaluated when tokens arrive on the incoming flows. The gateway passes tokens on while it is true. Example: `${approvals >= 2}`.

## Service task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Task

#### Implementation (BPMN)

**Kind:** Text.

Standard BPMN implementation attribute, for example `##WebService` or `##unspecified`. Activiti and Flowable read the Implementation section of the engine instead, so set the implementation there. Example: `##WebService`.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Parameters that jBPM passes to the work item handler when the task starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount` mapped to the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

### jBPM Task

#### Work Item Name

**Kind:** Text.

XML attribute: `drools:taskName`.

Default: (empty).

Name of the WorkItemHandler that runs this task (drools:taskName). The engine looks the handler up by this name, so it must match a handler registered in the engine or a work item definition (.wid) in the project. Example: `Log`.

## Script task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Script

#### Script format

**Kind:** Text.

Language of the script body, for example `groovy` or `javascript`. The engine needs a matching script engine on its classpath. Example: `groovy`.

#### Script

**Kind:** Multi-line text.

The code that the task runs, written in the script format above. Long scripts are stored in CDATA, so characters such as < need no escaping. Example: `execution.setVariable("total", 42);`.

## Send task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Task

#### Implementation (BPMN)

**Kind:** Text.

Standard BPMN implementation attribute, for example `##WebService` or `##unspecified`. Activiti and Flowable read the Implementation section of the engine instead, so set the implementation there. Example: `##WebService`.

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this send or receive task uses. Pick one of the messages defined in the Messages section. Example: `Msg_OrderShipped`.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Parameters that jBPM passes to the work item handler when the task starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount` mapped to the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

## Receive task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Task

#### Implementation (BPMN)

**Kind:** Text.

Standard BPMN implementation attribute, for example `##WebService` or `##unspecified`. Activiti and Flowable read the Implementation section of the engine instead, so set the implementation there. Example: `##WebService`.

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this send or receive task uses. Pick one of the messages defined in the Messages section. Example: `Msg_OrderShipped`.

#### Instantiate

**Kind:** Checkbox.

When ticked, the receive task can start a new process instance when its message arrives. Use it only for the first task of a process. Written as instantiate; the default is off.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Parameters that jBPM passes to the work item handler when the task starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount` mapped to the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

## User task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

#### Loop cardinality

**Kind:** Expression.

Number of instances when there is no collection: a whole number or an expression that yields one. Example: `3` or `${numberOfItems}`.

#### Completion condition

**Kind:** Expression.

Expression checked after each instance completes. When it is true the remaining instances are cancelled, for example when one approval is enough. Example: `${approved == true}`.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Inputs of the human task. jBPM reads TaskName, ActorId, GroupId, Priority, Comment, Skippable and similar names as task properties; any other name is passed as an ordinary parameter. Example: `TaskName` with the constant `ManagerReview`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

### jBPM Task

#### Work Item Name

**Kind:** Text.

XML attribute: `drools:taskName`.

Default: (empty).

Name of the WorkItemHandler that runs this task (drools:taskName). The engine looks the handler up by this name, so it must match a handler registered in the engine or a work item definition (.wid) in the project. Example: `Log`.

## Manual task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

## Business rule task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Task

#### Implementation (BPMN)

**Kind:** Text.

Standard BPMN implementation attribute, for example `##WebService` or `##unspecified`. Activiti and Flowable read the Implementation section of the engine instead, so set the implementation there. Example: `##WebService`.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Parameters that jBPM passes to the work item handler when the task starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount` mapped to the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

### jBPM Rules

#### Ruleflow Group

**Kind:** Text.

XML attribute: `drools:ruleFlowGroup`.

Default: (empty).

Ruleflow group of the Drools rules that this business rule task runs (drools:ruleFlowGroup). The rules in the group are fired when the task is reached. Example: `approval`.

## Call activity

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Call activity

#### Called element

**Kind:** Reference to an existing `process` element.

Process that this call activity starts, by id. The list shows the processes of this document. Example: `Process_Payment`.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Values passed from this process into the called process. Each row names a variable of the called process and gives the value: a variable of this process or a constant. Example: the input `childAmount` taken from the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Values copied back from the called process when it completes. Each row names a variable of the called process and the variable of this process that receives it. Example: the output `childResult` written to the process variable `total`.

## Task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

#### Loop condition

**Kind:** Expression.

Expression checked for each iteration of a standard loop. The loop repeats while it is true. Test before decides whether it is checked before the first run. Example: `${counter < 3}`.

#### Test before

**Kind:** Checkbox.

When ticked, the loop condition is checked before the first iteration (the activity may run zero times). When cleared, the activity runs once before the first check. Written as testBefore; the default is off.

#### Loop maximum

**Kind:** Text.

Upper limit on the iterations of a standard loop, as a whole number. Use it as a safety stop even when the loop condition should end the loop. Example: `10`.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Data inputs

#### Data inputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the parameter as the engine passes it to the task, for example the work item parameter name. Example: `Amount`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the value passed in. Pick a suggestion or type a class name. Example: `Integer`. |
| Mapping | Choice. Allowed values: `VARIABLE` (Process variable), `VALUE` (Value), `NONE` (None) | No | Where the value comes from. Process variable copies a variable into the parameter, Value passes a constant, and None leaves the parameter unset. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable whose value is passed in. Suggestions are the variables the process declares; a new name is declared with this type. Example: `amount`. Used only when `Mapping` is `VARIABLE`. |
| Value | Expression | No | Constant passed to the parameter, written as plain text. Example: `ManagerReview`. Used only when `Mapping` is `VALUE`. |

Parameters that jBPM passes to the work item handler when the task starts. Each row is one parameter and says where its value comes from. Example: the parameter `Amount` mapped to the process variable `amount`.

### Data outputs

#### Data outputs

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the result as the engine reports it back, for example the key of the result map. Example: `Result`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Java type of the returned value. Pick a suggestion or type a class name. Example: `String`. |
| Variable | Variable name (free text; suggestions are the process variables) | No | Process variable that receives the result when the activity completes. Leave it blank to ignore the result. Example: `status`. |

Results that the task returns when it completes. Each row names a result and the process variable that receives it. Example: the result `Result` written to the process variable `status`.

### jBPM Task

#### Work Item Name

**Kind:** Text.

XML attribute: `drools:taskName`.

Default: (empty).

Name of the WorkItemHandler that runs this task (drools:taskName). The engine looks the handler up by this name, so it must match a handler registered in the engine or a work item definition (.wid) in the project. Example: `Log`.

## Subprocess

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

## Event sub-process

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

## Start event (error, in event sub-process)

### Error event

#### Error

**Kind:** Reference to an existing `error` element, or a new one created from this field.

Error that this event throws or catches. Error codes are edited in the global Errors section. Example: `Err_OrderRejected`. With no error selected, this event catches every error.

### Start event

#### Is interrupting

**Kind:** Checkbox.

When the event fires, the enclosing scope is cancelled (default). Clear it for a non-interrupting event subprocess, which runs alongside the main flow. Written as isInterrupting.

## Boundary event (timer)

### Timer event

#### Type

**Kind:** Choice. Allowed values: `timeDate` (Date), `timeDuration` (Duration), `timeCycle` (Cycle).

How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle (repeats). Switching the type replaces the timer value. Example: Duration for a reminder two days after a task starts.

#### Expression

**Kind:** Expression.

The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00` (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).

### Boundary event

#### Interrupting

**Kind:** Checkbox.

When the event fires, the attached activity is cancelled (default). Clear it for a non-interrupting event, which starts a parallel path and leaves the activity running. Written as cancelActivity.

#### Attached to

**Kind:** Text.

The activity this boundary event is attached to. Place the event on the activity in the diagram to change it. Example: `Review order (Task_1)`.

## Boundary event (error)

### Error event

#### Error

**Kind:** Reference to an existing `error` element, or a new one created from this field.

Error that this event throws or catches. Error codes are edited in the global Errors section. Example: `Err_OrderRejected`. With no error selected, this event catches every error.

### Boundary event

#### Interrupting

**Kind:** Checkbox.

When the event fires, the attached activity is cancelled (default). Clear it for a non-interrupting event, which starts a parallel path and leaves the activity running. Written as cancelActivity.

#### Attached to

**Kind:** Text.

The activity this boundary event is attached to. Place the event on the activity in the diagram to change it. Example: `Review order (Task_1)`.

## Boundary event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

### Boundary event

#### Interrupting

**Kind:** Checkbox.

When the event fires, the attached activity is cancelled (default). Clear it for a non-interrupting event, which starts a parallel path and leaves the activity running. Written as cancelActivity.

#### Attached to

**Kind:** Text.

The activity this boundary event is attached to. Place the event on the activity in the diagram to change it. Example: `Review order (Task_1)`.

## Boundary event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

### Boundary event

#### Interrupting

**Kind:** Checkbox.

When the event fires, the attached activity is cancelled (default). Clear it for a non-interrupting event, which starts a parallel path and leaves the activity running. Written as cancelActivity.

#### Attached to

**Kind:** Text.

The activity this boundary event is attached to. Place the event on the activity in the diagram to change it. Example: `Review order (Task_1)`.

## Sequence flow

### Sequence flow

#### Condition

**Kind:** Expression (multi-line).

Condition that must be true for a token to take this flow. Use a boolean expression over the process variables; leave it blank for an unconditional flow. Example: `${amount > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `http://www.mvel.org/2.0`, `http://www.java.com/java`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

#### Is default flow

**Kind:** Checkbox.

The source exclusiveGateway takes this flow when no condition matches.

### jBPM Flow

#### Flow Priority

**Kind:** Whole number.

XML attribute: `drools:priority`.

Default: `1`.

Evaluation priority of this outgoing flow when a gateway checks several conditions (drools:priority, a whole number, default 1). Flows with a lower value are checked first. Example: `2`.
