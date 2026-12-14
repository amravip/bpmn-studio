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

### Diagram layout info bar

A process that has no diagram layout, or only part of one, cannot be shown with its shapes. Above the canvas, an info bar says so: **This process has no diagram layout.**, or **N elements have no shape in the diagram.** Its **Generate Layout** button adds the missing shapes and edges, the same as the toolbar's layout button. The change is one undo step, and existing shapes are kept. The bar disappears when the layout is complete. Files that are read-only on the canvas do not show the bar.

## Palette

The palette is on the canvas. It provides the BPMN 2.0 elements you can add: events, tasks, gateways, sequence flows, subprocesses, pools and lanes. Drag an element onto the canvas, or click an element and then a place on the canvas.

### Custom tasks in the palette

Custom tasks of the active runtime appear in the palette, after the standard BPMN tools and separated from them. For jBPM, these are the built-in tasks and the work items of the `.wid` files in the project of the open diagram (see [jBPM](jbpm.md)). Choose a custom task and click or drag on the canvas to place it, as with any other tool. The new task gets the defaults of its entry, for example its work item name, and its name is set to the entry's name. Undo removes the task and its defaults in two steps: first the defaults, then the task.

When the runtime offers more than four custom tasks, the palette shows one **Custom tasks** tool. Click it to pick a task from a list.

The palette updates when a `.wid` file in the project is added, changed or removed.

The properties panel's **Add ...** links for custom tasks place the new task in free space, to the right of the existing shapes, so it never lands on top of one.

## Properties panel

The **Properties** panel is on the right of the canvas. It shows the settings of the selected element. When nothing is selected, it shows the settings of the process.

From top to bottom, the panel contains:

1. **Header.** The element icon, its name, and a line with its type and ID.
2. **Problems.** The validation problems for the selected element, with a quick fix where one is available. This strip is hidden when the element has no problems.
3. **Sections.** Collapsible groups of settings. The **General** section holds **Name**, **ID**, and **Documentation**. Other sections depend on the element and the engine profile, for example **Implementation**, **Field injection**, or **Timer**. Click a section title to collapse or expand it.
4. **Custom Tasks.** Shown for the process or the diagram background when the active profile provides custom tasks. Each **Add** link adds a task to the canvas.

Single-line text fields commit when you leave the field or press **Enter**. Multi-line fields commit when you leave the field or press **Ctrl+Enter**. Press **Esc** to cancel an edit in progress.

Fields that refer to a Java class offer **Browse...** and, where the class does not exist, a link that creates it. These actions need a Java project in the workspace, and the Java development tools. Reference fields, such as the called element of a call activity, offer **Browse...** and **New...**.

Every field and every table column has help. To read it, hover over the field label or the table column header: the help text appears as a tooltip. For more detail, put the focus in the field and press **Ctrl+F1** to open a help popup. The popup shows the field name in bold, what the field does, and examples in a monospace font. Press **Esc** to close it and return the focus to the field. The [field reference](fields/README.md) lists every field of each engine profile, with its kind and its help text.

Fields that take an expression have a `${}` marker and an **Edit...** button. Click **Edit...**, or press **Ctrl+Space** in the field, to open the expression editor. The editor is resizable, and it remembers its size. Its **Expression** box has a message line that shows the field's live feedback: an error or a warning when the expression is not valid, or an explanation of what it means. Its **Variables** list shows the variables that are available at this element, grouped by where they come from (for example Process, Data objects, Form properties, Results, Multi-instance, or Engine). Type in the **Filter variables** box to narrow the list. Double-click a variable, or select it and choose **Insert**, to insert it at the caret. Snippets for common expression patterns are under **Snippets...**. **OK** applies the expression as one undo step. **Ctrl+Space** in an expression field offers the same variables. The expression field also checks the text while you type, so a problem shows before you leave the field.

The data input and data output tables have an editable **Variable** column, and the process variable and data object tables name their variables in the **Name** column. In the **Variable** column, type a name in the cell or open the drop-down list to pick one of the variables that the process already declares. A name that the process does not declare yet is declared with the type of its row, and the change is one undo step.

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

### Syntax view

The source is shown with line numbers. Tags, attribute names, attribute values, comments and CDATA sections each have their own colour, in light or dark colours to match the Eclipse theme. Ctrl+Z and Ctrl+Y undo and redo typing in this view. The find command (Ctrl+F) is not available here.

The error line of a file that is not well-formed XML is marked in the source, and the status line above the source names the problem. See [Recovery mode](#recovery-mode).

## Recovery mode

A file that is not well-formed XML, or that cannot be read as a BPMN diagram, does not open on the canvas. Instead of an empty editor, BPMN Studio opens the file in recovery mode:

- The page says **This BPMN file could not be opened as a diagram.** and shows the parser's message with its line and column, for example `At line 12, column 5: ...`.
- A **Problems** marker is added at the error line, so the problem also appears in the **Problems** view.
- **Show in XML Source** opens the **XML Source** tab, moves the caret to the error, and marks the line.
- **Open with Text Editor** opens the file in the standard Eclipse text editor.

To repair a file that can be repaired, fix the XML on the **XML Source** tab and click **Apply XML Source to Diagram**. When the XML is valid, the file is shown as a diagram. The file on disk does not change until you save it. Until then, the recovery page stays in place of the canvas.

A file that is rejected for security reasons, for example one with a DOCTYPE declaration or one above the size or nesting limits, is also not shown as a diagram. The page says so, and its XML can still be viewed on the **XML Source** tab, which is read-only. See [Zero-loss saving](#zero-loss-saving) and [Troubleshooting](troubleshooting.md#the-file-does-not-open-as-a-diagram).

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
- [Validation](validation.md) describes the problems shown in the editor and in the **Problems** view, the canvas markers and the quick fixes.
- [Field reference](fields/README.md) lists every property field of each engine profile, with its help text.
- [Getting started](getting-started.md#choose-the-engine-profile) explains how the engine profile of a file is chosen, and where to change it.
- [Activiti and Flowable](activiti-and-flowable.md) and [jBPM](jbpm.md) describe the properties each engine profile provides.
