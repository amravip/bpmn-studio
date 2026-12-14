# Field reference

This section lists every property field that BPMN Studio shows in the properties panel, for each engine profile. Each entry gives the field's label, its kind (text, expression, choice, checkbox, reference, table and so on), and its help text. The pages are grouped by BPMN element type. The **General** section of every element (**Name**, **ID** and **Documentation**) is described below, because it is not part of the generated pages.

| Page | Profile |
|---|---|
| [Generic BPMN 2.0](generic.md) | The Generic profile. It is used for files with no engine-specific settings. |
| [jBPM](jbpm.md) | The jBPM 7.74.1.Final profile. |
| [Flowable](flowable.md) | The Flowable 6 to 8 profile. |
| [Activiti](activiti.md) | The Activiti 5 to 9 profile. |

The pages are generated from the help text in the source code, so they always match what the editor shows. Do not edit them by hand. To change an entry, change its help text or field definition in the source, then regenerate the pages (see [Regenerating the pages](#regenerating-the-pages)).

## General section

Every element has a **General** section at the top of the properties panel. It is the same for all element types, so it is not repeated on the pages.

| Field | Kind | Help text |
|---|---|---|
| **Name** | Text | Display name of the element, shown on the diagram and in the Outline. Leave it blank to show the id. Example: `Review order`. |
| **ID** | Text | Unique id of the element in this file. Renaming updates every reference to it, such as the flows that connect to it. Example: `Task_ReviewOrder`. |
| **Documentation** | Multi-line text | Free text that describes the element for people who read the model. It is written as `documentation` and engines do not use it. Example: `Checks the order before payment.` |

## Where the help appears

Every field and every table column has help text. You can read it in two ways:

- **Hover tooltip.** Hover over a field label or a table column header. The help text appears as a tooltip.
- **Help popup.** Put the focus in the field and press **Ctrl+F1**. The popup shows the field name in bold, what the field does, and examples in a monospace font. Press **Esc** to close it and return the focus to the field.

The same text appears in both places, and it is the text of the field reference.

## Reading an entry

| Kind | Meaning |
|---|---|
| Text | Free text, typed into a single-line field. |
| Multi-line text | Free text that can span several lines, for example a script or a documentation text. |
| Expression | Text that the engine evaluates at run time, for example `${order.total > 10}`. See [Expression fields](#expression-fields). |
| Checkbox | A value that is either on or off. |
| Choice | One of a fixed list of values. The allowed values are listed in the entry. |
| Reference | A link to a message, signal, error or escalation defined in the file. You can choose an existing one, or create a new one from the field. |
| Java class name | The fully qualified name of a Java class, for example `com.example.MyDelegate`. The field offers **Browse...**, and where the class does not exist yet, a link that creates it. |
| Button | An action. Its help text says what it does. |
| Table | A list of rows, for example listeners or field injections. Each entry lists the columns of the table and their help text. Some tables have a nested table for each row. |

## Expression fields

An expression field takes an expression instead of plain text. Such a field has a `${}` marker and an **Edit...** button. Click **Edit...**, or press **Ctrl+Space** in the field, to open the expression editor. The editor lists the variables that are available at the element, and it shows the result of its check while you type. Ctrl+Space in the field offers the same variables.

The help text of an expression field includes an example of the expression form. For the editor, the variable list, the snippets and the checks, see [Properties panel](../editor.md#properties-panel). For the expression rules of each engine, see [Activiti and Flowable](../activiti-and-flowable.md) and [jBPM](../jbpm.md).

## Regenerating the pages

The pages are written by the test `FieldReferenceDocTest` in `tests/com.bpmnstudio.tests`. A normal build compares the committed pages with the generated text and fails when they differ. To regenerate them, run the build with the environment variable `BPMNSTUDIO_UPDATE_FIELD_DOCS=true` set. In PowerShell:

```powershell
$env:BPMNSTUDIO_UPDATE_FIELD_DOCS = "true"; .\mvnw.cmd -B clean install; Remove-Item Env:BPMNSTUDIO_UPDATE_FIELD_DOCS
```

Help text must be plain ASCII, because the pages are plain ASCII. The test fails and lists any non-ASCII character in a field.
