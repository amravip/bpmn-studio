# Editor reference

This page describes the BPMN Studio editor: its two tabs, toolbar, palette, properties panel, Outline view, keyboard shortcuts, preferences, and how it saves files.

## Tabs

The editor has two tabs at the bottom of the editor area.

| Tab | Purpose |
|---|---|
| **Diagram** | The canvas, the palette, the toolbar, and the properties panel. This is where you model the process. |
| **XML Source** | The BPMN 2.0 XML of the file, as text. Use it to inspect or edit the XML directly. |

The two tabs show the same document. Changes made on the **Diagram** tab appear in the **XML Source** tab, and the other way round when you apply them (see [XML Source tab](#xml-source-tab)).

## Toolbar

The toolbar sits above the canvas. Icons are grouped, and each icon shows its name as a tooltip.

| Group | Item | Action |
|---|---|---|
| Validation | **Validate** | Runs validation on the open diagram and refreshes the problem markers. |
| Edit | **Undo** | Reverts the last change. The tooltip names the change. |
| Edit | **Redo** | Reapplies the change that was undone. The tooltip names the change. |
| View | **Zoom in** | Zooms the canvas in. |
| View | **Zoom out** | Zooms the canvas out. |
| View | **Fit diagram to window** | Zooms so the whole diagram is visible. |
| View | **Actual size (100%)** | Resets the zoom to 100 percent. |
| View | **Show grid** | Toggles the background grid. This is a workspace preference, so every open editor follows it. |
| Layout | **Generate or repair diagram layout (BPMNDI)** | Creates or repairs the diagram geometry (BPMNDI shapes and edges) without changing the process semantics. |
| Export | **Export diagram as SVG or PNG** | The main part of the button exports SVG. The drop-down arrow offers **Export as SVG...** and **Export as PNG...**. |

At the right of the toolbar, the editor shows:

- The **validation summary**. It reads **No problems**, or the number of errors and warnings. Click it to open the **Problems** view.
- The **Runtime** combo, which selects the engine profile for the open file. See [Choose the engine profile](getting-started.md#choose-the-engine-profile).

Exported images use the light colours, even when the canvas is dark.

## Palette

The palette is on the canvas. It provides the BPMN 2.0 elements you can add: events, tasks, gateways, sequence flows, subprocesses, pools and lanes. Drag an element onto the canvas, or click an element and then a place on the canvas.

Custom tasks, such as the jBPM work items described in [jBPM](jbpm.md), are added from the properties panel rather than the palette.

## Properties panel

The **Properties** panel is on the right of the canvas. It shows the settings of the selected element. When nothing is selected, it shows the settings of the process.

From top to bottom, the panel contains:

1. **Header.** The element icon, its name, and a line with its type and ID.
2. **Problems.** The validation problems for the selected element, with a quick fix where one is available. This strip is hidden when the element has no problems.
3. **Sections.** Collapsible groups of settings. The **General** section holds **Name**, **ID**, and **Documentation**. Other sections depend on the element and the engine profile, for example **Implementation**, **Field injection**, or **Timer**. Click a section title to collapse or expand it.
4. **Custom Tasks.** Shown for the process or the diagram background when the active profile provides custom tasks. Each **Add** link adds a task to the canvas.

Single-line text fields commit when you leave the field or press **Enter**. Multi-line fields commit when you leave the field or press **Ctrl+Enter**. Press **Esc** to cancel an edit in progress.

Fields that refer to a Java class offer **Browse...** and, where the class does not exist, a link that creates it. These actions need a Java project in the workspace, and the Java development tools. Reference fields, such as the called element of a call activity, offer **Browse...** and **New...**.

Every field and every table column has help. An information icon (an "i") sits after each field label, and the table's label has one too. Click the icon, or put the focus in the field and press **Ctrl+F1**, to open a help popup. The popup shows the field name in bold, what the field does, and examples in a monospace font. Press **Esc** to close it and return the focus to the field. The same text is also shown as a tooltip when you hover over the label or a table column header.

Fields that take an expression have a `${}` marker and an **Edit...** button. Click **Edit...**, or press **Ctrl+Space** in the field, to open the expression editor. The editor is resizable, and it remembers its size. It highlights the expression, lists the variables that are available at this element grouped by where they come from (for example Process, Data objects, Form properties, Results, Multi-instance, or Engine), and offers snippets under **Snippets...**. Double-click a variable to insert it. **OK** applies the expression as one undo step. **Ctrl+Space** in an expression field offers the same variables.

## Outline view

The **Outline** view shows the structure of the diagram as a tree. Each entry shows the element type, its name, and its ID, for example `serviceTask: Score applicant (Task_Score)`. Select an entry to select the element on the canvas.

## Keyboard shortcuts

| Shortcut | Action |
|---|---|
| **Ctrl+Z** | Undo |
| **Ctrl+Y** or **Ctrl+Shift+Z** | Redo |
| **Ctrl+S** | Save (Eclipse standard) |
| **Ctrl+Enter** | Commit a multi-line text field in the properties panel |
| **Esc** | Cancel an edit in a properties panel field |

Undo and redo are handled by BPMN Studio's own command history, which also records property edits. The standard canvas shortcuts of bpmn-js, such as **Delete** to remove the selected element, are also enabled. This page does not list them all.

## XML Source tab

Edits in the **XML Source** tab are applied to the diagram when you:

- Click **Apply XML Source to Diagram**,
- save the file, or
- leave the tab.

If the XML is not valid when you leave the tab, BPMN Studio shows the error and asks you to fix the XML or to discard your XML changes. The diagram is kept as it was. Applying XML source is an undoable step.

## Preferences

Open **Window > Preferences > BPMN Studio** to set the workspace preferences.

| Setting | Options | Effect |
|---|---|---|
| **Default Target Runtime** | Each installed profile, including Generic BPMN 2.0 | The workspace setting used when a file has no file override or project setting. |
| **Diagram canvas theme** | **Match Eclipse theme** (default), **Light**, **Dark** | The colours of the canvas. **Match Eclipse theme** uses the dark canvas when the editor background is dark. |
| **Show background grid on the diagram canvas** | On or off | Shows or hides the grid. The toolbar's **Show grid** item changes the same setting. |

## Project property page

Right-click a project, choose **Properties**, and select **BPMN Studio** to set the project's target runtime. The choice is **(Inherit Workspace Setting / Auto-Detect)** by default, or one installed profile. The setting applies to the BPMN files in the project unless a file has its own override. The setting is stored in the project's Eclipse properties and does not change any BPMN file.

## Zero-loss saving

BPMN Studio keeps the content of your files intact.

- A file that you open and save without changes is written with exactly the same bytes as before.
- An edit changes only the XML that it touches. Everything else in the file stays as it was.
- Vendor namespaces and extension elements, for example `extensionElements` for Activiti or `drools:` attributes for jBPM, are preserved. This includes extensions for engines whose profile is not active.
- XML comments, CDATA sections and diagram elements that the editor does not change are preserved.

If a canvas change cannot be applied to the document safely, BPMN Studio shows the **XML Preservation Guard** message and reloads the canvas from the document, so the change is not applied.

Some files contain only BPMN choreography or conversation definitions and no process or collaboration. The canvas is read-only for those files, and the XML Source tab remains editable.

## See also

- [Getting started](getting-started.md) shows how to create and save a diagram.
- [Validation](validation.md) describes the problems shown in the editor and in the **Problems** view.
- [Activiti and Flowable](activiti-and-flowable.md) and [jBPM](jbpm.md) describe the properties each engine profile provides.
