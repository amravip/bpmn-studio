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
