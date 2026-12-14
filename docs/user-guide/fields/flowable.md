# Field reference: Flowable 6.x - 8.x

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

### Process starters

#### Candidate starter users

**Kind:** Text.

Users who may start this process, comma-separated. Leave it blank to let any user start it. Example: `alice,bob`.

#### Candidate starter groups

**Kind:** Text.

Groups whose members may start this process, comma-separated. Leave it blank for no group restriction. Example: `management,sales`.

### Data objects

#### Data objects

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the data object. Expressions, conditions and data mappings read and write it by this name, so use a plain identifier. Example: `order`. |
| Type | Variable name (free text; suggestions are the process variables) | No | Type of the data object. Pick a suggestion; BPMN Studio stores it as the matching XSD type, for example String becomes xsd:string. Example: `Integer`. |
| Initial value | Text | No | Optional value the variable starts with, written as text and converted by the engine to the variable type. Leave it blank to start without a value. Example: `ACME-1`. |

Data objects of the process, typed with XSD types. Expressions read and write each one by its name. Example: a data object `order` of type String.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

### Engine event listeners

#### Event listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Events | Text | No | Comma-separated engine events that the listener receives. Example: `TASK_CREATED,TASK_COMPLETED`. |
| Entity type | Text | No | Type of entity that the events belong to, for example `task` or `process-instance`. Example: `task`. |
| Java class | Java class name | No | Class that implements org.flowable.common.engine.api.delegate.event.FlowableEventListener. The engine calls it for each matching event. Example: `com.example.orders.OrderEventListener`. |
| Delegate expression | Expression | No | Expression that resolves to the listener bean, for matching events. Example: `${orderEventListener}`. |
| Throw event | Choice. Allowed values: (empty) (None), `signal` (Signal), `message` (Message), `error` (Error) | No | Throws a BPMN signal, message or error when the engine event occurs, instead of calling a class. None calls the class or expression. Example: `Signal`. |
| Signal name | Text | No | Name of the signal to throw when Throw event is Signal. Example: `orderUpdated`. Shown in the row dialog only. Used only when `Throw event` is `signal`. |
| Message name | Text | No | Name of the message to throw when Throw event is Message. Example: `orderMessage`. Shown in the row dialog only. Used only when `Throw event` is `message`. |
| Error code | Text | No | Error code to throw when Throw event is Error. Example: `ORDER_FAILED`. Shown in the row dialog only. Used only when `Throw event` is `error`. |

Listeners that receive engine events, such as task created or process started, for the whole process. Each row names the events and the class or expression that handles them.

## Start event (none)

### Start event

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Start event (timer)

### Timer event

#### Type

**Kind:** Choice. Allowed values: `timeDate` (Date), `timeDuration` (Duration), `timeCycle` (Cycle).

How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle (repeats). Switching the type replaces the timer value. Example: Duration for a reminder two days after a task starts.

#### Expression

**Kind:** Expression.

The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00` (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).

### Start event

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Timer extensions

#### Business calendar

**Kind:** Text.

Business calendar that the timer counts with, so that it fires on working days and hours only. Leave it blank for the engine's default calendar. Example: `businessHours`.

#### End date

**Kind:** Text.

Last moment at which a cycle timer fires, as an ISO-8601 timestamp. Example: `2027-12-31T23:59:00`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Start event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

### Start event

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Start event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

### Start event

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Start event (conditional)

### Conditional event

#### Condition

**Kind:** Expression (multi-line).

Condition that starts this conditional event: the event fires when the expression becomes true. Use a boolean expression over the process variables. Example: `${order.total > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `groovy`, `javascript`, `juel`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

### Start event

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate catch event (timer)

### Timer event

#### Type

**Kind:** Choice. Allowed values: `timeDate` (Date), `timeDuration` (Duration), `timeCycle` (Cycle).

How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle (repeats). Switching the type replaces the timer value. Example: Duration for a reminder two days after a task starts.

#### Expression

**Kind:** Expression.

The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00` (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).

### Timer extensions

#### Business calendar

**Kind:** Text.

Business calendar that the timer counts with, so that it fires on working days and hours only. Leave it blank for the engine's default calendar. Example: `businessHours`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate catch event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate catch event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate catch event (conditional)

### Conditional event

#### Condition

**Kind:** Expression (multi-line).

Condition that starts this conditional event: the event fires when the expression becomes true. Use a boolean expression over the process variables. Example: `${order.total > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `groovy`, `javascript`, `juel`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate catch event (link)

### Link event

#### Link name

**Kind:** Text.

Name shared by a link throw event and its link catch event. A pair of link events connects two places of the same process without a sequence flow. Example: `ToPayment`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate throw event (link)

### Link event

#### Link name

**Kind:** Text.

Name shared by a link throw event and its link catch event. A pair of link events connects two places of the same process without a sequence flow. Example: `ToPayment`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate throw event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

### Signal throw

#### Asynchronous

**Kind:** Checkbox.

Delivers the signal in a job that runs later, instead of inside the current transaction (async). Off by default.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate throw event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate throw event (escalation)

### Escalation event

#### Escalation

**Kind:** Reference to an existing `escalation` element, or a new one created from this field.

Escalation that this event throws or catches. Escalation codes are edited in the global Escalations section. Example: `Esc_SlaBreached`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Intermediate throw event (none)

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (terminate)

### Terminate

#### Terminate all

**Kind:** Checkbox.

Ends every running instance of the process, not only the one that reaches this end event (terminateAll). Off by default.

#### Terminate multi-instance

**Kind:** Checkbox.

Ends all instances of the multi-instance activity that contains this end event (terminateMultiInstance). Off by default.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (error)

### Error event

#### Error

**Kind:** Reference to an existing `error` element, or a new one created from this field.

Error that this event throws or catches. Error codes are edited in the global Errors section. Example: `Err_OrderRejected`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (message)

### Message event

#### Message

**Kind:** Reference to an existing `message` element, or a new one created from this field.

Message that this event sends or waits for. Pick one of the messages defined in the Messages section of this document. Example: `Msg_OrderShipped`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (signal)

### Signal event

#### Signal

**Kind:** Reference to an existing `signal` element, or a new one created from this field.

Signal that this event throws or catches. Pick one of the signals defined in the Signals section. Example: `Sig_PriceChanged`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (escalation)

### Escalation event

#### Escalation

**Kind:** Reference to an existing `escalation` element, or a new one created from this field.

Escalation that this event throws or catches. Escalation codes are edited in the global Escalations section. Example: `Esc_SlaBreached`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (cancel)

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (compensation)

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## End event (none)

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Inclusive gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

#### Default flow

**Kind:** Choice. One of the flows that leave this gateway, or (none).

Outgoing flow that is taken when no other condition is true. Choose one of the flows that leave this gateway, or (none) to have no default. Set a default when a token may match no condition.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Parallel gateway

### Gateway

#### Gateway direction

**Kind:** Choice. Allowed values: `Unspecified`, `Converging`, `Diverging`, `Mixed`.

Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run the process.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Implementation

#### Implementation type

**Kind:** Choice. Allowed values: (empty) (Not set), `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `mail` (Mail), `shell` (Shell), `camel` (Camel), `mule` (Mule), `http` (HTTP), `external-worker` (External worker), `dmn` (DMN), `send-event` (Send event), `case` (Case).

How this service task runs: a Java class, a delegate bean expression, an expression, or a built-in task such as mail or shell. Switching the type clears the other implementation settings. Example: Java class.

#### Java class

**Kind:** Java class name, implementing `org.flowable.engine.delegate.JavaDelegate`.

Fully qualified class that implements org.flowable.engine.delegate.JavaDelegate. The engine calls its execute method when the task runs. Example: `com.example.orders.ReserveStockDelegate`.

#### Delegate expression

**Kind:** Expression.

Expression that resolves to a bean the engine can call; the bean must implement the delegate interface. Use it for beans managed by the application, such as Spring beans. Example: `${reserveStock}`.

#### Expression

**Kind:** Expression.

Expression that the engine evaluates when the task runs. Call a bean method to run code and pass execution to read the process. Must not be empty. Example: `${orderService.approve(execution)}`.

#### Result variable

**Kind:** Text.

Process variable that receives the result of the task. Leave it blank to discard the result. Example: `approvalResult`.

#### Skip expression

**Kind:** Expression.

Expression checked before the task runs. When it is true the task is skipped and the flow continues. Example: `${skipApproval == true}`.

#### Triggerable

**Kind:** Checkbox.

Waits for a trigger signal before the task continues, as Flowable triggerable service tasks do. Flowable only; off by default.

#### Result variable local scope

**Kind:** Checkbox.

Stores the result in the local scope of the task instead of the process scope (useLocalScopeForResultVariable). Flowable only; off by default.

#### Result variable transient

**Kind:** Checkbox.

Keeps the result as a transient variable, so that it is not persisted (storeResultVariableAsTransient). Flowable only; off by default.

### Field injection

#### Field injection

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Fields that the engine injects into the Java delegate before it runs. Each row is one field with a name and a literal or expression value. Example: a field `recipient` with the value `ops@example.com`.

### Error mapping

#### Exception mapping

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Error code | Text | No | BPMN error code that the task throws for this exception. An error boundary event with the same code catches it. Example: `PAYMENT_FAILED`. |
| Include children | Checkbox (true or false; empty means the engine default) | No | Also maps subclasses of the exception class, not only the class itself. Example: tick it to map every IOException. |
| Exception class | Java class name | No | Fully qualified Java exception class to map. Example: `com.example.PaymentException`. |

Maps Java exceptions thrown by the delegate to BPMN errors, so that an error boundary event can catch them. Rows are checked in order. Example: map PaymentException to PAYMENT_FAILED.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

### Mail task

#### to

**Kind:** Expression.

Recipient address of the mail, or several addresses separated by commas. Expressions are evaluated when the task runs. Example: `${customerEmail}`.

#### from

**Kind:** Expression.

Sender address of the mail. Expressions are allowed. Example: `noreply@example.com`.

#### subject

**Kind:** Expression.

Subject line of the mail. Expressions are evaluated when the task runs. Example: `Order ${orderId} shipped`.

#### cc

**Kind:** Expression.

Carbon copy recipients, separated by commas. Expressions are allowed. Example: `manager@example.com`.

#### bcc

**Kind:** Expression.

Blind carbon copy recipients, separated by commas. Expressions are allowed. Example: `audit@example.com`.

#### charset

**Kind:** Text.

Character set of the mail text. Example: `UTF-8`.

#### html

**Kind:** Expression (multi-line).

HTML body of the mail, for formatted messages. Expressions are allowed. Example: `<p>Your order ${orderId} has shipped.</p>`.

#### text

**Kind:** Expression (multi-line).

Plain text body of the mail. Expressions are allowed. Example: `Your order ${orderId} has shipped.`

#### htmlVar

**Kind:** Text.

Process variable that holds the HTML body of the mail, used instead of the html field. Example: `mailHtml`.

#### textVar

**Kind:** Text.

Process variable that holds the plain text body of the mail, used instead of the text field. Example: `mailText`.

#### ignoreException

**Kind:** Checkbox.

Ignores an exception of this task, so that the process continues (ignoreException). Example: `true`.

#### exceptionVariableName

**Kind:** Text.

Process variable that receives the exception when the mail cannot be sent and the exception is ignored. Example: `mailError`.

### Shell task

#### command

**Kind:** Expression.

Program that the shell task runs, with its full path or a name on the PATH. Expressions are allowed. Example: `/usr/bin/convert`.

#### arg1

**Kind:** Expression.

Argument 1 passed to the command, after the arguments before it. Expressions are allowed. Example: `${inputFile}`.

#### arg2

**Kind:** Expression.

Argument 2 passed to the command, after the arguments before it. Expressions are allowed. Example: `${inputFile}`.

#### arg3

**Kind:** Expression.

Argument 3 passed to the command, after the arguments before it. Expressions are allowed. Example: `${inputFile}`.

#### arg4

**Kind:** Expression.

Argument 4 passed to the command, after the arguments before it. Expressions are allowed. Example: `${inputFile}`.

#### arg5

**Kind:** Expression.

Argument 5 passed to the command, after the arguments before it. Expressions are allowed. Example: `${inputFile}`.

#### wait

**Kind:** Checkbox.

Waits for the command to finish before the task completes (wait). Example: `true`.

#### redirectError

**Kind:** Checkbox.

Redirects the error output of the command into its standard output (redirectError). Example: `true`.

#### cleanEnv

**Kind:** Checkbox.

Runs the command with a clean environment instead of the environment of the engine (cleanEnv). Example: `true`.

#### outputVariable

**Kind:** Text.

Process variable that receives the output of the command. Example: `commandOutput`.

#### errorCodeVariable

**Kind:** Text.

Process variable that receives the exit code of the command. Example: `exitCode`.

#### directory

**Kind:** Expression.

Working directory of the command. Expressions are allowed. Example: `/var/data/orders`.

### HTTP task

#### requestMethod

**Kind:** Text.

HTTP method of the call, such as GET, POST, PUT or DELETE. Example: `POST`.

#### requestUrl

**Kind:** Expression.

URL that the HTTP task calls. Expressions are evaluated when the task runs. Example: `${baseUrl}/orders`.

#### requestHeaders

**Kind:** Expression.

Request headers as comma-separated name:value pairs. Expressions are allowed. Example: `Content-Type:application/json`.

#### requestBody

**Kind:** Expression (multi-line).

Body sent with the request. Expressions are allowed. Example: `{"orderId": "${orderId}"}`.

#### requestTimeout

**Kind:** Text.

Timeout of the request in milliseconds. Example: `5000`.

#### disallowRedirects

**Kind:** Checkbox.

Does not follow HTTP redirects, so a redirect is returned as the response (disallowRedirects). Example: `true`.

#### failStatusCodes

**Kind:** Text.

Status codes that make the task fail, as a comma-separated list. Ranges such as 4xx are allowed. Example: `4xx,5xx`.

#### handleStatusCodes

**Kind:** Text.

Status codes that are accepted as a normal response instead of failing the task. Example: `404`.

#### ignoreException

**Kind:** Checkbox.

Ignores an exception of this task, so that the process continues (ignoreException). Example: `true`.

#### saveRequestVariables

**Kind:** Checkbox.

Stores the request details (method, URL, headers and body) in process variables (saveRequestVariables). Example: `true`.

#### saveResponseParameters

**Kind:** Checkbox.

Stores the response status and headers in process variables (saveResponseParameters). Example: `true`.

#### saveResponseParametersTransient

**Kind:** Checkbox.

Stores the response parameters as transient variables, so that they are not persisted (saveResponseParametersTransient). Example: `true`.

#### saveResponseVariableAsJson

**Kind:** Checkbox.

Stores the response body as a JSON object rather than text (saveResponseVariableAsJson). Example: `true`.

#### resultVariablePrefix

**Kind:** Text.

Prefix of the process variables that hold the response of the call. Example: `orderCall`.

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

### Script task

#### Result variable

**Kind:** Text.

Process variable that receives the value returned by the script. Leave it blank to discard the result. Example: `scriptResult`.

#### Auto-store variables

**Kind:** Checkbox.

Stores the variables that the script changes back into the process when it ends, so that later steps can read them (autoStoreVariables). Off by default.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Implementation

#### Implementation type

**Kind:** Choice. Allowed values: (empty) (Not set), `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `mail` (Mail), `shell` (Shell), `camel` (Camel), `mule` (Mule), `http` (HTTP), `external-worker` (External worker), `dmn` (DMN), `send-event` (Send event), `case` (Case).

How this service task runs: a Java class, a delegate bean expression, an expression, or a built-in task such as mail or shell. Switching the type clears the other implementation settings. Example: Java class.

#### Java class

**Kind:** Java class name, implementing `org.flowable.engine.delegate.JavaDelegate`.

Fully qualified class that implements org.flowable.engine.delegate.JavaDelegate. The engine calls its execute method when the task runs. Example: `com.example.orders.ReserveStockDelegate`.

#### Delegate expression

**Kind:** Expression.

Expression that resolves to a bean the engine can call; the bean must implement the delegate interface. Use it for beans managed by the application, such as Spring beans. Example: `${reserveStock}`.

#### Expression

**Kind:** Expression.

Expression that the engine evaluates when the task runs. Call a bean method to run code and pass execution to read the process. Must not be empty. Example: `${orderService.approve(execution)}`.

#### Result variable

**Kind:** Text.

Process variable that receives the result of the task. Leave it blank to discard the result. Example: `approvalResult`.

#### Skip expression

**Kind:** Expression.

Expression checked before the task runs. When it is true the task is skipped and the flow continues. Example: `${skipApproval == true}`.

#### Triggerable

**Kind:** Checkbox.

Waits for a trigger signal before the task continues, as Flowable triggerable service tasks do. Flowable only; off by default.

#### Result variable local scope

**Kind:** Checkbox.

Stores the result in the local scope of the task instead of the process scope (useLocalScopeForResultVariable). Flowable only; off by default.

#### Result variable transient

**Kind:** Checkbox.

Keeps the result as a transient variable, so that it is not persisted (storeResultVariableAsTransient). Flowable only; off by default.

### Field injection

#### Field injection

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Fields that the engine injects into the Java delegate before it runs. Each row is one field with a name and a literal or expression value. Example: a field `recipient` with the value `ops@example.com`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### User task

#### Assignee

**Kind:** Expression.

The user the task is assigned to. Assigned tasks are not offered to candidate users or groups. Expressions are allowed. Example: `${initiator}`.

#### Candidate users

**Kind:** Text.

Users who may claim the task, comma-separated. A candidate claims the task and then completes it. Example: `alice,bob`.

#### Candidate groups

**Kind:** Text.

Groups whose members may claim the task, comma-separated. Example: `management,finance`.

#### Owner

**Kind:** Text.

Owner of the task, for example a user who delegated it. Use Assignee for the user who must complete the task. Example: `manager`.

#### Priority

**Kind:** Expression.

Priority of the task as a whole number. Higher numbers are more urgent in task lists, and the engine default is 50. Expressions are allowed. Example: `75`.

#### Due date

**Kind:** Expression.

When the task is due: an ISO-8601 timestamp, or a duration counted from the moment the task is created. Expressions are allowed. Example: `PT8H` (eight hours) or `${dueDate}`.

#### Business calendar

**Kind:** Text.

Business calendar that counts the due date, for working days and hours only. Leave it blank for the engine's default calendar. Example: `businessHours`.

#### Category

**Kind:** Text.

Category label of the task, used to group and filter tasks in task lists. It does not change how the task runs. Example: `approvals`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to complete the task. Example: `orderReviewForm`.

#### Skip expression

**Kind:** Expression.

Expression checked when the task is reached. When it is true the task is skipped and the flow continues. Example: `${skipReview == true}`.

#### Task id variable

**Kind:** Text.

Process variable that receives the id of the task when it is created. Flowable only. Example: `reviewTaskId`.

#### Task completer variable

**Kind:** Text.

Process variable that receives the id of the user who completed the task. Flowable only. Example: `reviewer`.

#### Form field validation

**Kind:** Checkbox.

Checks the form field values when the task is completed (formFieldValidation). Flowable only. Example: tick it to reject a submission with a missing required field.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Task listeners

#### Task listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `create`, `assignment`, `complete`, `delete` | Yes | Task event that runs the listener: create, assignment, complete or delete. Example: `complete`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.TaskListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

### Multi-instance

#### Collection

**Kind:** Expression.

Expression that yields the collection to iterate. One instance runs for each item. Example: `${orderItems}`.

#### Element variable

**Kind:** Text.

Process variable that holds the current item of the collection in each instance. Example: `orderItem`.

#### Element index variable

**Kind:** Text.

Process variable that holds the zero-based index of the current instance. Example: `itemIndex`.

## Manual task

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Implementation

#### Implementation type

**Kind:** Choice. Allowed values: (empty) (Not set), `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `mail` (Mail), `shell` (Shell), `camel` (Camel), `mule` (Mule), `http` (HTTP), `external-worker` (External worker), `dmn` (DMN), `send-event` (Send event), `case` (Case).

How this service task runs: a Java class, a delegate bean expression, an expression, or a built-in task such as mail or shell. Switching the type clears the other implementation settings. Example: Java class.

#### Java class

**Kind:** Java class name, implementing `org.flowable.engine.delegate.JavaDelegate`.

Fully qualified class that implements org.flowable.engine.delegate.JavaDelegate. The engine calls its execute method when the task runs. Example: `com.example.orders.ReserveStockDelegate`.

#### Delegate expression

**Kind:** Expression.

Expression that resolves to a bean the engine can call; the bean must implement the delegate interface. Use it for beans managed by the application, such as Spring beans. Example: `${reserveStock}`.

#### Expression

**Kind:** Expression.

Expression that the engine evaluates when the task runs. Call a bean method to run code and pass execution to read the process. Must not be empty. Example: `${orderService.approve(execution)}`.

#### Result variable

**Kind:** Text.

Process variable that receives the result of the task. Leave it blank to discard the result. Example: `approvalResult`.

#### Skip expression

**Kind:** Expression.

Expression checked before the task runs. When it is true the task is skipped and the flow continues. Example: `${skipApproval == true}`.

#### Triggerable

**Kind:** Checkbox.

Waits for a trigger signal before the task continues, as Flowable triggerable service tasks do. Flowable only; off by default.

#### Result variable local scope

**Kind:** Checkbox.

Stores the result in the local scope of the task instead of the process scope (useLocalScopeForResultVariable). Flowable only; off by default.

#### Result variable transient

**Kind:** Checkbox.

Keeps the result as a transient variable, so that it is not persisted (storeResultVariableAsTransient). Flowable only; off by default.

### Field injection

#### Field injection

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Fields that the engine injects into the Java delegate before it runs. Each row is one field with a name and a literal or expression value. Example: a field `recipient` with the value `ops@example.com`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Called instance

#### Inherit variables

**Kind:** Checkbox.

Passes all variables of this process to the called process when it starts. Use the input mappings to pass only selected variables. Off by default.

#### Business key

**Kind:** Expression.

Business key given to the instance that the call starts, for search and correlation. Example: `${orderId}`.

#### Inherit business key

**Kind:** Checkbox.

Gives the called instance the business key of this process instance, so that related instances can be found together. Off by default.

#### Called element type

**Kind:** Choice. Allowed values: `key` (Key), `id` (Id).

Whether the called process is looked up by its key or by its id. Flowable only. Example: Key for a process with the key `paymentProcess`.

#### Same deployment

**Kind:** Checkbox.

Looks up the called process only in the deployment of this process (sameDeployment). Flowable only; on by default.

#### Fallback to default tenant

**Kind:** Checkbox.

If the called process is not found in this tenant, looks it up in the default tenant. Flowable only; off by default.

#### Process instance name

**Kind:** Expression.

Name of the instance that the call starts, shown in instance lists. Flowable only. Expressions are allowed. Example: `Payment for ${orderId}`.

#### Id variable

**Kind:** Text.

Process variable that receives the id of the instance that the call starts. Flowable only. Example: `paymentInstanceId`.

#### Complete asynchronously

**Kind:** Checkbox.

Completes the call in a job, not in the same transaction (completeAsync). Flowable only; off by default.

### Input mappings

#### Input mappings

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Source | Text | No | Variable that provides the value: of this process for input mappings, of the called process for output mappings. Example: `orderId`. |
| Source expression | Expression | No | Expression that produces the value instead of a source variable. Example: `${order.total * 1.2}`. |
| Target | Text | No | Variable that receives the value: of the called process for input mappings, of this process for output mappings. Example: `orderId`. |
| Target expression | Expression | No | Expression for the variable that receives the value, instead of a target name. Flowable only. Example: `${targetName}`. Shown in the row dialog only. |
| All variables | Choice. Allowed values: (empty) (No), `all` (All) | No | Maps all variables instead of one (variables="all"). Choose All to pass or return every variable. Flowable only. Example: All. Shown in the row dialog only. |

Variables passed into the called process when it starts. Each row maps one variable or expression. Example: a row that maps `orderId` to `orderId`.

### Output mappings

#### Output mappings

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Source | Text | No | Variable that provides the value: of this process for input mappings, of the called process for output mappings. Example: `orderId`. |
| Source expression | Expression | No | Expression that produces the value instead of a source variable. Example: `${order.total * 1.2}`. |
| Target | Text | No | Variable that receives the value: of the called process for input mappings, of this process for output mappings. Example: `orderId`. |
| Target expression | Expression | No | Expression for the variable that receives the value, instead of a target name. Flowable only. Example: `${targetName}`. Shown in the row dialog only. |
| All variables | Choice. Allowed values: (empty) (No), `all` (All) | No | Maps all variables instead of one (variables="all"). Choose All to pass or return every variable. Flowable only. Example: All. Shown in the row dialog only. |

Variables copied from the called process back into this process when it ends. Each row maps one variable or expression. Example: a row that maps `paymentId` to `paymentId`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Subprocess

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Event sub-process

### Loop

#### Loop type

**Kind:** Choice. Allowed values: `none` (None), `standard` (Standard loop), `parallel` (Parallel multi-instance), `sequential` (Sequential multi-instance).

None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or sequential multi-instance: runs once per item of a collection or per cardinality, all at once or one after another. Example: Sequential for items that must be handled in order.

### Activity

#### For compensation

**Kind:** Checkbox.

When ticked, the activity is a compensation handler: it runs only to undo a completed activity when a compensation event is thrown. Written as isForCompensation; the default is off. Leave it off for normal activities.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Start event (error, in event sub-process)

### Error event

#### Error

**Kind:** Reference to an existing `error` element, or a new one created from this field.

Error that this event throws or catches. Error codes are edited in the global Errors section. Example: `Err_OrderRejected`. With no error selected, this event catches every error.

### Start event

#### Is interrupting

**Kind:** Checkbox.

When the event fires, the enclosing scope is cancelled (default). Clear it for a non-interrupting event subprocess, which runs alongside the main flow. Written as isInterrupting.

#### Initiator variable

**Kind:** Text.

Process variable that receives the id of the user who started the process. Use it to route a later step back to the starter. Example: `initiator`.

#### Form key

**Kind:** Text.

Key of the form that the user fills in to start the process. Example: `orderStartForm`.

### Form properties

#### Form properties

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Id | Text | Yes | Id of the form field. The submitted value is stored in the process variable of the same name unless Variable is set. Example: `approved`. |
| Name | Text | No | Label shown next to the field in the form. Example: `Approve the order?`. |
| Type | Choice. Allowed values: `string` (String), `long` (Long), `boolean` (Boolean), `date` (Date), `enum` (Enum), `double` (Double) | No | Type of the value: String, Long, Boolean, Date or Enum (and Double in Flowable). Example: Boolean for a yes or no decision. |
| Variable | Text | No | Process variable that the field reads and writes, when it differs from the id. Example: `orderApproved`. Shown in the row dialog only. |
| Expression | Expression | No | Expression that reads the value or writes the submitted value. Example: `${order.approved}`. Shown in the row dialog only. |
| Default | Text | No | Value shown before the user changes the field. Example: `false`. Shown in the row dialog only. |
| Date pattern | Text | No | Pattern used to read and show Date values, in Java date format. Example: `dd-MM-yyyy`. Shown in the row dialog only. Used only when `Type` is `date`. |
| Required | Checkbox (true or false; empty means the engine default) | No | The user must give a value before the form can be submitted. Example: tick it for an approval decision. |
| Readable | Checkbox (true or false; empty means the engine default) | No | The field is shown to the user in the form. Example: tick it to display a value that the user should see. Shown in the row dialog only. |
| Writable | Checkbox (true or false; empty means the engine default) | No | The user may change the value in the form. Clear it to show a value that cannot be edited. Example: tick it for an input field. Shown in the row dialog only. |

Each row also has a nested table, Enum values. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Value id | Text | Yes | Id of one enum value, which is stored when the user chooses it. Example: `approve`. |
| Value name | Text | No | Text that the user sees for one enum value. Example: `Approve`. |

Form fields that the engine shows for the task or start event. Each row is one field with an id and a type. Enum fields list their values in the nested table.

### Error variables

#### Error variable name

**Kind:** Text.

Process variable that receives the error caught by this event. Flowable only. Example: `caughtError`.

#### Error variable local scope

**Kind:** Checkbox.

Stores the error variable in the local scope of the activity instead of the process scope (errorVariableLocalScope). Flowable only; off by default.

#### Error variable transient

**Kind:** Checkbox.

Keeps the error variable in memory only, so that it is not written to the database (errorVariableTransient). Flowable only; off by default.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Timer extensions

#### Business calendar

**Kind:** Text.

Business calendar that the timer counts with, so that it fires on working days and hours only. Leave it blank for the engine's default calendar. Example: `businessHours`.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Error variables

#### Error variable name

**Kind:** Text.

Process variable that receives the error caught by this event. Flowable only. Example: `caughtError`.

#### Error variable local scope

**Kind:** Checkbox.

Stores the error variable in the local scope of the activity instead of the process scope (errorVariableLocalScope). Flowable only; off by default.

#### Error variable transient

**Kind:** Checkbox.

Keeps the error variable in memory only, so that it is not written to the database (errorVariableTransient). Flowable only; off by default.

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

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

### Asynchronous continuation

#### Asynchronous

**Kind:** Checkbox.

Runs this step in a job that the job executor picks up later, so the transaction commits before the process continues (async). Use it to split long transactions. Off by default.

#### Exclusive

**Kind:** Checkbox.

Jobs of one process instance run one at a time (exclusive). Keep it on unless the job must run in parallel with another job of the same instance. On by default.

#### Failed job retry

**Kind:** Text.

Retry cycle for a failed asynchronous job: a repeating interval, five retries seven minutes apart in the example. Blank removes the setting, so the engine default applies. Example: `R5/PT7M`.

#### Async leave

**Kind:** Checkbox.

Leaves the activity in a job after it completes, so the outgoing flow runs in a later transaction (asyncLeave). Flowable only; off by default.

#### Async leave exclusive

**Kind:** Checkbox.

Jobs of the async leave run one at a time per process instance (asyncLeaveExclusive). Flowable only; off by default.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `start`, `end` | Yes | Event that runs the listener: start when the element is entered, end when it is left. Example: `end`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.

## Sequence flow

### Sequence flow

#### Condition

**Kind:** Expression (multi-line).

Condition that must be true for a token to take this flow. Use a boolean expression over the process variables; leave it blank for an unconditional flow. Example: `${amount > 1000}`.

#### Condition language

**Kind:** Text.

Ctrl+Space offers `groovy`, `javascript`, `juel`.

Language of the condition expression, written as the language attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space lists the languages the active engine offers. Example: `groovy`.

#### Is default flow

**Kind:** Checkbox.

The source exclusiveGateway takes this flow when no condition matches.

### Execution listeners

#### Execution listeners

**Kind:** Table, one row per entry. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Event | Choice. Allowed values: `take` | Yes | Event that runs the listener: take, when the token takes the sequence flow. Example: `take`. |
| Type | Choice. Allowed values: `class` (Java class), `delegateExpression` (Delegate expression), `expression` (Expression), `script` (Script) | Yes | How the listener is implemented: a Java class, a delegate expression, an expression, or a script (Flowable). Example: Java class. |
| Java class | Java class name | Yes | Class that implements org.flowable.engine.delegate.ExecutionListener. The engine calls it when the event occurs. Example: `com.example.orders.AuditListener`. Used only when `Type` is `class`. |
| Expression | Expression | Yes | Expression that resolves to the listener bean, or an expression evaluated when the event occurs. Example: `${auditBean}`. Used only when `Type` is `delegateExpression`, `expression`. |
| Script language | Text | No | Language of the script body, for example `groovy` or `javascript`. Flowable only. Example: `groovy`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Script | Text | No | Script that runs when the event occurs. Flowable only; long scripts are stored in CDATA. Example: `execution.setVariable("audited", true);`. Shown in the row dialog only. Used only when `Type` is `script`. |
| Transaction phase | Choice. Allowed values: (empty) (Default), `before-commit` (Before commit), `committed` (Committed), `rolled-back` (Rolled back) | No | When the listener runs relative to the transaction: before commit, after commit, or after a rollback. Default runs it in the transaction of the event. Example: `committed`. Shown in the row dialog only. |

Each row also has a nested table, Injected fields. Columns:

| Column | Kind | Required | Description |
|---|---|---|---|
| Name | Text | Yes | Name of the field. The Java class or expression reads the injected value by this name. Example: `recipient`. |
| Kind | Choice. Allowed values: `string` (String), `expression` (Expression) | No | String: the value is the literal text. Expression: the value is evaluated when the task runs. Example: Expression for `${order.total}`. |
| Value | Expression | No | Literal text, or an expression such as `${orderId}` when Kind is Expression. Multi-line values are written as CDATA. Example: `${orderId}`. |

Listeners that the engine calls when the event occurs, in the order listed. Use them to run code or set variables at a point in the lifecycle. Example: an end listener that calls a Java class.
