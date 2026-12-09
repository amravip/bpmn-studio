# Activiti and Flowable XML extensions

What developers add by hand to `.bpmn` files for Activiti (`xmlns:activiti="http://activiti.org/bpmn"`)
and Flowable (`xmlns:flowable="http://flowable.org/bpmn"`), and what BPMN Studio edits today.
This is the specification for roadmap item 1b (engine wiring in the properties panel).

**Sources (checked 2026-12-08):**
- the attribute and element names in each engine's XML converter, `BpmnXMLConstants.java`:
  - Activiti tag `activiti-6.0.0`;
  - Flowable `main`;
- the Activiti 6 user guide;
- the Flowable BPMN constructs guide.

Not yet checked against Activiti 7 sources.

**Key fact:** every name in the Activiti 6 converter also exists in Flowable, with the same element
structure. Only the prefix differs. Flowable adds more (column F only below). One shared
editor design can serve both engines, with Flowable-only features switched on per runtime.

Legend: **A** = Activiti 6 and Flowable, **F** = Flowable only. *Today* = editable in BPMN Studio 1.1.

## Service task and other Java-backed activities

| What | XML (prefix `activiti:` or `flowable:`) | Engines | Today |
|---|---|---|---|
| Java class | `class="com.acme.MyDelegate"` | A | yes |
| Delegate bean | `delegateExpression="${myBean}"` | A | yes |
| Method expression | `expression="#{svc.call(execution)}"` | A | yes |
| Result variable | `resultVariableName="r"` (Flowable also `resultVariable`) | A | yes |
| Store result locally / transient | `useLocalScopeForResultVariable`, `storeResultVariableAsTransient` | F | yes |
| Skip | `skipExpression="${skip}"` | A | yes |
| Triggerable (wait for signal) | `triggerable="true"` | F | yes |
| Built-in type | `type="mail" \| "shell" \| "camel" \| "mule"`; F adds `"http"`, `"external-worker"` (`topic=`), `"dmn"`, `"send-event"`, `"case"` | A / F | yes |
| Field injection | `<field name="x" stringValue="..."/>`, `expression="${..}"`, or child `<string>` / `<expression>` | A | yes |
| Exception to BPMN error | `<mapException errorCode="E1" includeChildExceptions="true">com.acme.Ex</mapException>` | A | yes |

Built-in task field names:
- **mail:** to, from, subject, cc, bcc, charset, html, text, htmlVar, textVar, ignoreException, exceptionVariableName.
- **shell:** command, arg1 to arg5, wait, redirectError, cleanEnv, outputVariable, errorCodeVariable, directory.
- **http (F):**
  - request: requestMethod, requestUrl, requestHeaders, requestBody, requestTimeout, disallowRedirects;
  - status and error handling: failStatusCodes, handleStatusCodes, ignoreException;
  - saving variables: saveRequestVariables, saveResponseParameters, saveResponseParametersTransient, saveResponseVariableAsJson, resultVariablePrefix.

## Listeners (any process, activity, event or sequence flow, inside `extensionElements`)

| What | XML | Engines | Today |
|---|---|---|---|
| Execution listener | `<executionListener event="start\|end\|take" class\|expression\|delegateExpression="..."/>` with optional nested `<field>` | A | yes |
| Task listener (user task) | `<taskListener event="create\|assignment\|complete\|delete" class\|expression\|delegateExpression="..."/>` | A | yes |
| Transaction phase | `onTransaction="committed\|rolled-back\|before-commit"` | A | yes |
| Script listener | `type="script"` with `<script language="groovy">...</script>` | F | yes |
| Engine event listener (process) | `<eventListener events="TASK_CREATED,..." entityType="task" class\|delegateExpression="..." throwEvent="signal\|message\|error" .../>` | A | yes |

## User task

| What | XML | Engines | Today |
|---|---|---|---|
| Assignee | `assignee="${initiator}"` | A | yes |
| Candidate users | `candidateUsers="kermit, gonzo"` | A | yes |
| Candidate groups | `candidateGroups="management"` | A | yes |
| Owner, priority, category | `owner=`, `priority=`, `category=` | A | yes |
| Due date | `dueDate="${date}"` (Date, ISO-8601, or duration `PT30M`) and `businessCalendarName=` | A | yes |
| Form key | `formKey="request"` | A | yes |
| Form fields | `<formProperty id name type variable expression default datePattern required readable writable>` with `<value id name/>` for enums | A | yes |
| Skip | `skipExpression=` | A | yes |
| Store task id / completer | `taskIdVariableName=`, `taskCompleterVariableName=`, `formFieldValidation=` | F | yes |
| Custom identity link | `<customResource name="businessAdministrator">` + `resourceAssignmentExpression` | A | no |

## Start event and process

| What | XML | Engines | Today |
|---|---|---|---|
| Initiator variable | `initiator="initiator"` on startEvent | A | yes |
| Start form | `formKey=` and `<formProperty>` on startEvent | A | yes |
| Who may start | `candidateStarterUsers=`, `candidateStarterGroups=` on process | A | yes |

## Script task

| What | XML | Engines | Today |
|---|---|---|---|
| Language and script | standard `scriptFormat` + `<script>` | BPMN | yes (core) |
| Result variable | `resultVariable=` | A | yes |
| Auto-store variables | `autoStoreVariables="true"` | A | yes |

## Call activity

| What | XML | Engines | Today |
|---|---|---|---|
| Called process | standard `calledElement` | BPMN | yes (core, with workspace picker) |
| Variable in/out | `<in source\|sourceExpression="..." target="..."/>`, `<out .../>` (F adds `targetExpression`, `variables="all"`) | A / F | yes |
| Inherit variables | `inheritVariables="true"` | A | yes |
| Business key | `businessKey="${key}"`, `inheritBusinessKey="true"` | A | yes |
| Lookup and naming | `calledElementType="key\|id"`, `sameDeployment`, `fallbackToDefaultTenant`, `processInstanceName`, `idVariableName`, `completeAsync` | F | yes |

## Async, jobs, multi-instance

| What | XML | Engines | Today |
|---|---|---|---|
| Async before | `async="true"`, `exclusive="false"` | A | yes |
| Async leave | `asyncLeave="true"`, `asyncLeaveExclusive` | F | yes |
| Retry policy | `<failedJobRetryTimeCycle>R5/PT7M</failedJobRetryTimeCycle>` | A | yes |
| Collection | `collection="${list}"`, `elementVariable="item"`, `elementIndexVariable` on `multiInstanceLoopCharacteristics` | A | no (core edits cardinality/condition) |
| Aggregation | `<variableAggregation target="..." >` | F | no |

## Events

| What | XML | Engines | Today |
|---|---|---|---|
| Timer definition | standard `timeDate` / `timeDuration` / `timeCycle` | BPMN | yes (core) |
| Timer end date and calendar | `endDate=` on timeCycle, `businessCalendarName=` | A | yes |
| Signal scope | `scope="processInstance"` on `<signal>` | A | no |
| Async signal throw | `async="true"` on signalEventDefinition | A | yes |
| Terminate all | `terminateAll="true"`, `terminateMultiInstance` | A | yes |
| Error variables | `errorVariableName`, `errorVariableLocalScope`, `errorVariableTransient` on `errorEventDefinition` | F | yes |

## Coverage today

BPMN Studio 1.1 edits the attributes and nested elements marked *yes* above through the properties panel
(sections built by `com.bpmnstudio.runtime.activitifamily`). Each edit is one undoable command, and the
Activiti and Flowable runtimes share the same editor, validators and quick fixes.

## Verified with the engines' own parsers

`tests/com.bpmnstudio.engine.compat` edits a diagram through the properties panel's commands, saves it, and
parses the result with each engine's `BpmnXMLConverter`. It runs against Activiti 5.22.0, 6.0.0 and 9.0.0, and
Flowable 6.0.0 and 8.0.0. Every attribute and nested element marked *yes* above reads back with the expected
value. Features a release does not have are skipped by name. Findings:
- **Timer end date:** all five releases read `endDate` from `timeCycle`, where BPMN Studio writes it.
- **Error references:** boundary events keep the `errorRef` id. The engines map it to the `<error>` element's
  `errorCode` through `BpmnModel.getErrors()`.
- **Activiti 9.0 parser bug:** a multi-instance activity whose `</...LoopCharacteristics>` is directly followed
  by the activity's end tag makes the parser drop the rest of the process, silently. BPMN Studio warns
  (`activiti.multiInstance.compactEndTag`) and offers a one-click fix that adds a line break.
- **Sequence-flow listeners:** Activiti 5 runs them on every take, whatever their `event`. Activiti 6+ and
  Flowable run only `event="take"`. Files from Activiti 5 often say `start`, so BPMN Studio warns rather than
  failing them.

Still not covered (XML Source tab only):
- custom identity links (`<customResource>` with `resourceAssignmentExpression`);
- variable aggregation (`<variableAggregation>`, Flowable);
- signal scope (`scope="processInstance"` on the root `<signal>`, a root element the core section owns);
- Camel and Mule settings, and the configuration of Flowable `dmn`, `send-event` and `case` tasks beyond their type.
