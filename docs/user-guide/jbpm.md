# jBPM

This page describes the jBPM 7.74.1.Final engine profile: the Drools settings it edits, the human and built-in tasks, custom tasks from `.wid` work item definitions, and the jBPM validation rules.

## Profile

| Item | Value |
|---|---|
| Engine | jBPM 7.74.1.Final (jBPM 7.x baseline) |
| Feature | **BPMN Studio - jBPM Runtime Extension (7.74.1.Final)** |
| Vendor namespace | Drools, `http://www.jboss.org/drools`, prefix `drools:` |
| Also declared | BPSim, prefix `bpsim:` |

BPMN Studio selects this profile automatically when a file uses jBPM execution settings, such as `drools:packageName` or `drools:taskName`, on its elements. A file that declares the Drools namespace without such settings is still matched to jBPM, with lower confidence. You can choose the profile for a file in the **Runtime** combo of the editor. See [Choose the engine profile](getting-started.md#choose-the-engine-profile).

The **drools:** attributes are written into the BPMN XML when you set them. Other content in the file, including the Eclipse BPMN2 Modeler's designer metadata in the same namespace, is preserved.

## Process settings

Select the process to edit these settings in the **jBPM Process** section.

| Setting | Attribute | Notes |
|---|---|---|
| **Package Name** | `drools:packageName` | The KIE package of the process. Recommended for deployment. |
| **Process Version** | `drools:version` | The process version. |
| **Ad-Hoc Process** | `drools:adHoc` | A checkbox. Runs the process in ad-hoc mode. |

## Task settings

| Setting | Available on | Attribute | Notes |
|---|---|---|---|
| **Work Item Name** (section **jBPM Task**) | Task, service task, user task | `drools:taskName` | The name of the registered `WorkItemHandler`. |
| **Ruleflow Group** (section **jBPM Rules**) | Business rule task | `drools:ruleFlowGroup` | The Drools ruleflow group that the task executes. |
| **Script Dialect** (section **jBPM Script**) | Script task | `scriptFormat` | The script dialect. The values are `http://www.java.com/java`, `http://www.mvel.org/2.0` and `http://www.javascript.com/javascript`, for Java, MVEL and JavaScript. The default is Java. |
| **Flow Priority** (section **jBPM Flow**) | Sequence flow | `drools:priority` | The priority of the flow. |

## Process variables

A process variable is a value that the process keeps while it runs. Expressions, conditions and data mappings read and write it by name. Select the process to edit the **Process variables** section. Each row has a **Name**, which is a plain identifier such as `amount`, and a **Type**, which is a Java type such as `Integer` or a fully qualified class name such as `com.acme.Order`. The Type field suggests the types already used in the process.

## Data inputs and outputs

Service, user, send, receive and business rule tasks, the generic task and call activities have a **Data inputs** and a **Data outputs** section. These sections map values between the process and the activity:

- A **data input** passes a value into the activity. Its **Name** is the parameter name that the engine passes, for example the work item parameter name. Its **Mapping** is one of:
  - **Process variable** copies the value of a process variable into the parameter. Set **Variable** to the name of the variable.
  - **Value** passes a constant, written as plain text, in **Value**. Use it for a fixed setting such as `ManagerReview`.
  - **None** leaves the parameter unset.
- A **data output** returns a value from the activity. Its **Name** is the key of the result as the engine reports it. Its **Variable** is the process variable that receives the result when the activity completes. A blank **Variable** ignores the result.

A variable that the process does not declare yet is declared automatically when you type its name in a **Variable** cell, with the type of the row. Undo removes the mapping and the declaration together.

### User task inputs

The data inputs of a user task are the inputs of the human task. jBPM reads `TaskName`, `ActorId`, `GroupId`, `Priority`, `Comment`, `Skippable` and similar names as task properties. Any other name is passed as an ordinary parameter. For example, a data input named `TaskName` with the constant `ManagerReview` sets the name of the task.

### Call activity mapping

A call activity starts another process and maps values in both directions. The **Data inputs** of the call activity name the variables of the called process that receive a value, and the **Data outputs** name the variables of the called process whose values are copied back. For example, a data input named `childAmount` with the process variable `amount` copies the parent's `amount` into the child process, and a data output named `childResult` with the process variable `total` copies the child's `childResult` back into the parent's `total` when the child completes.

## Human tasks

A user task is a jBPM human task. Give it a **name**, or set **Work Item Name** to the task name of the handler. A user task with neither is reported as a warning. See [Validation rules](#validation-rules).

## Built-in service tasks

Three built-in tasks ship with the profile. They are listed under **Custom Tasks** in the properties panel of the process. Each one adds a task element whose work item name is set to the name of its handler, and whose parameters are the handler's inputs.

| Task | Work item name | Parameters |
|---|---|---|
| **REST Service** | `Rest` | Inputs `Url`, `Method`, `ContentData`. Outputs `Result`, `Status`. |
| **Send Email** | `Email` | Inputs `From`, `To`, `Subject`, `Body`. |
| **Log Message** | `Log` | Input `Message`. |

## Custom tasks from `.wid` files

A `.wid` file is a jBPM work item definition. BPMN Studio reads the `.wid` files in the project of the open diagram, and each work item they define becomes a custom task. The custom task appears in the **Custom Tasks** section of the properties panel, under the process, and adds a service task with the work item name and the inputs and outputs that the file declares.

Reading a `.wid` file never runs it. BPMN Studio parses the file as data only. Its handlers, scripts and classes are not loaded or executed, as required by the security rules of the editor.

The custom tasks are scoped to the project of the diagram. A diagram offers the work items of its own project's `.wid` files, not those of other projects.

The custom tasks are also in the **palette**, in a group of their own after the standard BPMN tools. Choose one and click or drag on the canvas to place it. The new task gets the work item name and the other defaults of its entry. With more than four custom tasks, the palette shows one **Custom tasks** tool that lists them. See [Custom tasks in the palette](editor.md#custom-tasks-in-the-palette).

BPMN Studio keeps the list of custom tasks up to date while an editor is open:

- A new `.wid` file, or a change to an existing one, is read again.
- A deleted `.wid` file is removed from the list.

When a diagram is opened, BPMN Studio rebuilds the list for that diagram's project from the `.wid` files that exist at that moment, so a `.wid` file deleted while no editor was open is dropped then.

## Validation rules

The jBPM profile adds the following rules. Each rule id starts with `jbpm.`.

| Rule id | Severity | Condition | Quick fix |
|---|---|---|---|
| `jbpm.process.missingPackageName` | Warning | An executable jBPM process does not declare `drools:packageName`. | **Add default drools:packageName='com.example.process'** adds the attribute and the `drools` namespace declaration. |
| `jbpm.businessRuleTask.missingRuleFlowGroup` | Error | A business rule task has no `drools:ruleFlowGroup`. | None. |
| `jbpm.scriptTask.unsupportedDialect` | Warning | A script task names a `scriptFormat` that is not one of the jBPM 7.74 dialects: Java, MVEL or JavaScript. | None. |
| `jbpm.userTask.missingName` | Warning | A user task has no name and no `drools:taskName`. | None. |

A data association whose source or target refers to an element or a variable that does not exist in the document is an error of the core validation for every profile (`core.dataAssociation.danglingReference`). When the missing reference is a process variable (the source of a data input or the target of a data output), the error offers the quick fix **Declare process variable '<name>'**. It declares the variable on the process, with the type of the mapping, in one undo step. A missing element reference, such as the target of a data input, has no quick fix.

## Working with jBPM files

1. Create the file with the wizard and select **jBPM 7.74.1.Final** as the target runtime, or open an existing jBPM file.
2. Select the process and set **Package Name**. Use the quick fix for `jbpm.process.missingPackageName` if the attribute is missing.
3. Select a user task and set its name or **Work Item Name**.
4. Add custom tasks from the **Custom Tasks** section, or add the built-in REST, email and log tasks.
5. Check the **Problems** view and fix the errors and warnings.

## See also

- [Activiti and Flowable](activiti-and-flowable.md) describes the other engine profiles.
- [Validation](validation.md) explains how and when the rules run.
- [Editor](editor.md) describes the properties panel.
- [Known limitations](known-limitations.md) lists current constraints.
