# Troubleshooting

This page lists common problems with BPMN Studio for Eclipse, their causes and fixes, and explains where to find the log and how to report a bug.

## The diagram canvas is blank

The **Diagram** tab shows the canvas in an embedded web view that the operating system provides. If the canvas does not appear, the editor shows the message **Unable to initialize embedded BPMN diagram canvas**, followed by the reason. The **XML Source** tab remains available, so you can still inspect and edit the file.

Check the following, in order.

1. Confirm the web view for your operating system:
   - **Windows:** Microsoft Edge WebView2. It is built into Windows 11. On Windows 10, install the **Microsoft Edge WebView2 Runtime** if it is missing.
   - **Linux:** the WebKitGTK runtime, installed from your distribution's packages.
   - **macOS:** WKWebView, which macOS provides.
2. Restart Eclipse after installing the runtime.
3. Open the **Error Log** view (see [Find the log](#find-the-log)) and look for messages that mention the browser or the canvas.

If the canvas still fails to start, use the **XML Source** tab, and report the problem as described in [Report a problem](#report-a-problem).

## The runtime is detected wrongly

BPMN Studio chooses the engine profile of a file in this order: file override, project setting, workspace setting, auto-detection, and Generic BPMN 2.0. See [Choose the engine profile](getting-started.md#choose-the-engine-profile).

To override the detected profile for one file, select the profile in the **Runtime** combo in the editor toolbar. The choice is stored with the file in the workspace and does not change the BPMN XML.

To set a profile for every file in a project, right-click the project, choose **Properties**, and select **BPMN Studio**.

To set the default for the workspace, open **Window > Preferences > BPMN Studio** and change **Default Target Runtime**.

Two messages indicate a runtime selection problem:

| Message | Cause | Fix |
|---|---|---|
| **Requested target runtime '...' is not installed or failed to load. Falling back to Generic BPMN 2.0 with full XML preservation.** | A file override or project setting names a profile that is not installed, or whose bundle failed to load. | Install the matching feature from [Installation](installation.md#features), or choose another profile in the **Runtime** combo. |
| **Multiple target runtimes matched this BPMN file; using Generic BPMN 2.0 until you choose a profile.** | The file matches two profiles with equal confidence. | Choose the profile in the **Runtime** combo. |

## The file shows engine-specific errors or warnings

Engine rules apply to the profile that is active for the file. A file that is meant for another engine, or for no engine, shows rules that do not apply to it.

- Check the **Runtime** combo. If the file is meant for the Generic BPMN 2.0 profile, select **Generic BPMN 2.0**.
- A warning such as `foreignNamespace` means the file uses another engine's extensions. Apply the quick fix **Convert activiti: extensions to flowable:** or the reverse, or select the engine the file was written for.
- A warning on a sequence-flow condition, such as `activiti.condition.notExpression`, means the condition is not written as an expression. Apply the quick fix **Wrap in ${...}**.

The rules and their quick fixes are listed in [Validation](validation.md), [Activiti and Flowable](activiti-and-flowable.md#engine-specific-rules) and [jBPM](jbpm.md#validation-rules).

## Save fails or the XML Preservation Guard appears

The message **XML Preservation Guard** means that a change made on the canvas could not be applied to the document safely. The canvas is reloaded from the document, and the change is not applied. Undo the most recent change if the result is not what you expect, and report the case if it reproduces. See [Zero-loss saving](editor.md#zero-loss-saving).

The message **Save Failed** with the text *Could not safely save BPMN file* means the file was not written. Check the message for the cause, for example a read-only file, and correct it, then save again.

## The XML Source tab shows an error

Leaving the **XML Source** tab with invalid XML asks you to fix the XML or discard your XML changes. The diagram is kept as it was until you choose. See [XML Source tab](editor.md#xml-source-tab).

## The file does not open as a diagram

A file whose XML is malformed, for example a closing tag that does not match its opening tag, still opens in the editor. Instead of the diagram, the editor shows **This BPMN file could not be opened as a diagram.** with the parser's message and its line and column. The file's tab keeps the file name, and the same problem appears in the **Problems** view at that line.

To repair the file:

1. Click **Show in XML Source**. The caret moves to the reported line. The source is shown with line numbers, and you can edit it.
2. Fix the XML, then click **Apply XML Source to Diagram**. When the XML parses, the editor shows the diagram. Nothing is written to disk until you save.
3. If you prefer another editor, click **Open with Text Editor**, which opens the file in Eclipse's default text editor.

Files rejected for security reasons are different. A DOCTYPE declaration, or a file larger than 25 MiB or nested deeper than 128 levels, is never shown as a diagram. The message says why. You can still view its XML source to see what the file contains, but the source is read-only.

## The process has no diagram layout

A process without BPMNDI shapes (for example, one written by hand or generated by a tool that omits the layout) cannot be drawn. The editor shows an info bar above the canvas. Click **Generate Layout** to add the missing shapes. This is an undoable change and keeps existing shapes. See [Diagram layout info bar](editor.md#diagram-layout-info-bar).

## Java class actions are unavailable

The **Browse...** button and the class link need the Java development tools and a Java project in the workspace. The properties panel shows a message that states which of these is missing. Install the Java development tools from **Help > Install New Software...**, or open the BPMN file in a Java project.

## The file changed on disk

If a file changes on disk while the editor has unsaved edits, BPMN Studio asks whether to discard the edits and reload. If there are no unsaved edits, it reloads the file silently. Save your work before you change a file in another tool.

## The custom tasks of a jBPM project are missing or out of date

Custom tasks come from the `.wid` files of the project of the open diagram. A change to a `.wid` file is read when a BPMN editor is open. If no editor is open, restart Eclipse to refresh the list after you delete a file. See [Known limitations](known-limitations.md#custom-tasks-from-wid-files).

## Find the log

BPMN Studio reports unexpected errors to the Eclipse log.

- To view the **Error Log**, choose **Window > Show View > Other...**, expand **General**, and select **Error Log**. Entries that mention BPMN Studio come from its plug-ins.
- The raw log is stored in the `.metadata/.log` file inside the Eclipse workspace folder.

Include the relevant entries when you report a problem.

## Report a problem

Report bugs and request features on [GitHub issues](https://github.com/amravip/bpmn-studio/issues). Include the following information:

- The version of Eclipse and of BPMN Studio. To find the version of BPMN Studio, open **Help > About Eclipse IDE**, click **Installation Details**, and select the BPMN Studio features.
- The operating system and its version.
- The engine profile of the file, and whether the problem happens in the **Diagram** tab, the **XML Source** tab, or both.
- The steps that reproduce the problem.
- The matching entries from the **Error Log** view.
- A small BPMN file that shows the problem, if you can share one. Remove any confidential names or content first.

For a security vulnerability, do not open a public issue. See [SECURITY.md](../../SECURITY.md) for the reporting process.

## See also

- [Installation](installation.md) covers the requirements and installation steps.
- [Known limitations](known-limitations.md) lists current constraints.
- [Editor](editor.md) describes the controls referred to here.
