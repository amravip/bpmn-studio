# Getting started with BPMN Studio

This page shows how to create a BPMN 2.0 diagram, open an existing file, build a small process, save it, and choose the engine profile that a file uses.

## Create a new diagram

1. Choose **File > New > Other...**.
2. Expand **BPMN Studio**, select **BPMN 2.0 Diagram**, and click **Next**.
3. Complete the page. The fields are described below.
4. Click **Finish**. The wizard creates the file and opens it in the BPMN Studio editor.

![The New BPMN 2.0 Diagram wizard with the folder, file name, process name and ID, executable option, target runtime, and starter template fields](../marketplace/screenshots/03-new-diagram-wizard.png)

### Wizard fields

| Field | Default | Purpose |
|---|---|---|
| **Folder** | The folder selected in the workspace, if any | Workspace folder that receives the file. The folder must exist in an open project. |
| **File name** | `process.bpmn` | File name. `.bpmn` is added when the name has neither `.bpmn` nor `.bpmn2`. |
| **Process name** | `Order Processing` | Name shown in the engine's task lists and administration tools. |
| **Process ID** | Derived from the process name | Key used to start the process from code. It must start with a letter or `_` and use only letters, digits, `_`, `-` or `.`. |
| **Executable (deployable to an engine)** | Selected | Sets `isExecutable="true"`. Engines skip processes that are not executable when they deploy a file. |
| **Target runtime** | See [Choose the engine profile](#choose-the-engine-profile) | Engine that runs the process. The wizard declares the engine's namespaces in the file and uses the engine's target namespace. |
| **Starter template** | **Simple Process (Start -> Task -> End)** | **Empty Process**, **Simple Process (Start -> Task -> End)**, or **Collaboration (Two Pools with Message Flow)**. |

The process ID follows the process name until you type an ID of your own. The wizard remembers the last target runtime and starter template for the next diagram.

## Open an existing file

BPMN Studio opens files with the extensions `.bpmn` and `.bpmn2` in its editor. In the Project Explorer, double-click the file. To choose the editor explicitly, right-click the file and select **Open With > BPMN Studio Editor**.

Files that BPMN Studio did not create are read as they are. Vendor extensions, comments and unrelated diagram data are kept when you save. See [Zero-loss saving](editor.md#zero-loss-saving).

Sample diagrams are in the `examples/diagrams` folder of the source repository:

| File | Shows |
|---|---|
| `order-approval.bpmn` | A standard process |
| `flowable-loan-review.bpmn` | A Flowable process with service tasks and listeners |
| `jbpm-order-approval.bpmn2` | A jBPM process with Drools settings |
| `partial-layout.bpmn2` | A file whose diagram geometry is incomplete |
| `validation-errors.bpmn` | A file with intentional validation problems |

To use a sample, copy it into a project with **File > Import...** and then **General > File System**, or copy it in the Project Explorer.

## A five-minute walkthrough

This procedure creates a process with a user task and a service task.

1. Create a file named `order.bpmn` with the **Simple Process (Start -> Task -> End)** template and the **Generic BPMN 2.0** target runtime. Click **Finish**.
2. On the **Diagram** tab, select the task on the canvas. The **Properties** panel on the right shows its settings. Set **Name** to `Review order`.
3. Use the palette on the canvas to add a second task after the first one, and connect the two tasks with a sequence flow.
4. Select the new task and set its **Name** in the **Properties** panel. Each change is applied to the diagram immediately.
5. Check the **Problems** summary above the canvas. Click it to open the **Problems** view when problems exist.
6. Press **Ctrl+S** to save.

To use Java classes in the service task, select a runtime that supports them, such as Activiti or Flowable, as described in [Activiti and Flowable](activiti-and-flowable.md).

## Save

Press **Ctrl+S**, or choose **File > Save**. Saving writes the file with its original formatting for everything you did not change. A file you did not edit is written byte for byte the same as before. To save under another name, choose **File > Save As...**.

If the file changes on disk while the editor has unsaved edits, BPMN Studio asks whether to discard them and reload. Without unsaved edits, it reloads the file silently.

## Choose the engine profile

Each file is handled by one engine profile, also called the target runtime. The profile decides which properties the **Properties** panel offers, which engine-specific rules run, and which namespaces the wizard writes.

BPMN Studio picks the profile in this order. The first setting that is present wins.

1. **File override.** Set with the **Runtime** combo in the editor toolbar. The choice is stored with the file in the workspace, not in the BPMN XML.
2. **Project setting.** Set on the project's property page, **BPMN Studio**. Right-click the project, choose **Properties**, and select **BPMN Studio**. The setting applies to every BPMN file in the project that has no file override.
3. **Workspace setting.** Set in **Window > Preferences > BPMN Studio** with **Default Target Runtime**.
4. **Auto-detection.** BPMN Studio reads the file and selects the profile whose engine it recognizes. Activiti and Flowable files are recognized by their engine namespaces, and jBPM files by jBPM execution settings. If more than one profile matches with equal confidence, BPMN Studio uses Generic BPMN 2.0 and shows a message in the status line.
5. **Generic BPMN 2.0.** Standard BPMN 2.0 with schema and core rules only. Its properties panel has a **Process variables** section, so the variables that a process declares can be edited and suggested in expressions. It has no engine-specific settings or data mappings.

If a file override or a project setting names a profile that is not installed, BPMN Studio uses Generic BPMN 2.0 and reports that in the status line. The file is not changed.

Switching the profile with the **Runtime** combo does not rewrite the BPMN XML. Engine-specific values that do not belong to the new profile stay in the file until you change them.

The wizard picks the initial **Target runtime** in the same order as the editor: the project setting, then the workspace default (when you have set one in the preferences to a specific engine), then the runtime you chose last in the wizard, and then Generic BPMN 2.0.

## See also

- [Editor](editor.md) describes the tabs, toolbar, and panels.
- [Activiti and Flowable](activiti-and-flowable.md) and [jBPM](jbpm.md) describe the engine profiles.
- [Validation](validation.md) explains the problems that BPMN Studio reports.
