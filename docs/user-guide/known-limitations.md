# Known limitations

This page lists the current constraints of BPMN Studio for Eclipse, with a workaround where one exists. Items are grouped by area.

## Custom tasks from `.wid` files

BPMN Studio reads `.wid` work item definitions when a BPMN editor opens, and keeps the custom tasks they define in memory for the rest of the Eclipse session. While a BPMN Studio editor is open, adding, changing, moving or deleting a `.wid` file is picked up immediately.

- **A `.wid` file deleted while no BPMN editor is open is not forgotten.** Its custom tasks stay in the **Custom Tasks** section of the properties panel until Eclipse is restarted.

- The custom tasks are not limited to one project. Tasks from `.wid` files of a project that was scanned earlier in the session can appear in the editors of other projects until Eclipse restarts.
- BPMN Studio scans the project of the diagram that is opened. A `.wid` file in another project is not read until a diagram in that project is opened.

Workaround: restart Eclipse after you delete a `.wid` file while no BPMN editor is open.

## Validation

- Validation is not part of the Eclipse build. BPMN Studio does not register a project builder. Check many files with **Validate BPMN 2.0 Diagrams** on selected files or folders, or with the [command-line validator](cli.md) in your build.
- Java class checks and the Java class actions (**Browse...** and creating a class) need a Java project and the Java development tools. Without them, the properties panel explains why the actions are unavailable.
- The jBPM rules check the structure of the file, not the behaviour of work item handlers. BPMN Studio reads `.wid` files as data and never runs them.
- The Generic BPMN 2.0 profile checks the schema and the core rules only. It has no engine rules.

## Canvas

- The diagram canvas needs the web view that the operating system provides: Microsoft Edge WebView2 on Windows, WebKitGTK on Linux, and WKWebView on macOS. If it cannot start, the editor shows a message, and the **XML Source** tab remains available. See [Troubleshooting](troubleshooting.md#the-diagram-canvas-is-blank).
- The canvas is read-only for files that contain BPMN choreography or conversation definitions but no process or collaboration. Use the **XML Source** tab to edit those files.
- The bpmn.io watermark on the canvas must remain visible. This is a condition of the bpmn-js license, and BPMN Studio does not hide or change it.

## Editing and saving

- Changes made in the **XML Source** tab are applied when you save, when you click **Apply XML Source to Diagram**, or when you leave the tab. Invalid XML is not applied. You must fix it or discard it.
- The secure XML parser rejects files larger than 25 MiB, and files nested deeper than 128 levels.
- Only files with the extensions `.bpmn` and `.bpmn2` open in the BPMN Studio editor.
- The XML preservation rules keep content that the editor does not model. This means that a file written by another tool can keep settings that the BPMN Studio profile does not show in the properties panel. Edit such settings in the **XML Source** tab.

## Engine profiles

- Switching the runtime with the **Runtime** combo does not change the XML. Engine-specific values that belong to another profile stay in the file. The quick fix **Convert activiti: extensions to flowable:** (and the reverse) must be applied by hand to move a file between Activiti and Flowable.
- Custom tasks are added from the **Custom Tasks** section of the properties panel, when the process or the diagram background is selected. They are not part of the palette.
- The Activiti and Flowable profiles support the versions listed in [Activiti and Flowable](activiti-and-flowable.md#supported-versions). Other versions of these engines are not tested.

## See also

- [Troubleshooting](troubleshooting.md) describes how to resolve common problems.
- [Report a problem](troubleshooting.md#report-a-problem) explains where to send bug reports.
