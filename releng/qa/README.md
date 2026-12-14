# Visual QA (Windows)

`docs/UX-GUIDELINES.md` requires screenshots of the running editor for every UI change.
`eclipse-qa.ps1` makes that repeatable without touching your everyday Eclipse.

## One-time setup

1. Copy an Eclipse install (2025-03 or later) to a throwaway folder, for example
   `D:\eclipse-qa`. Never point the script at the Eclipse you work in: `install` changes its
   p2 profile.
2. Create a workspace folder with a project to open, for example `D:\qa-ws\samples` holding a
   `.project` file and the diagrams from `examples/diagrams/`. Import it once with
   **File > Import > Existing Projects into Workspace**.

## Each iteration

```powershell
$env:BPMN_QA_ECLIPSE = 'D:\eclipse-qa'     # lets shot/click/keys find the right window
.\mvnw.cmd clean install                     # builds repository/target/repository
.\releng\qa\eclipse-qa.ps1 -Action install -Eclipse D:\eclipse-qa
.\releng\qa\eclipse-qa.ps1 -Action launch  -Eclipse D:\eclipse-qa -Workspace D:\qa-ws
.\releng\qa\eclipse-qa.ps1 -Action shot    -Out shots\editor.png
.\releng\qa\eclipse-qa.ps1 -Action click   -X 703 -Y 512            # pixels in the shot image
.\releng\qa\eclipse-qa.ps1 -Action type    -X 1470 -Y 280 -Text 'Review order request' -Enter
.\releng\qa\eclipse-qa.ps1 -Action click   -X 646 -Y 143            # e.g. Export SVG
.\releng\qa\eclipse-qa.ps1 -Action savefile -Out shots\export.svg      # completes the Save dialog
.\releng\qa\eclipse-qa.ps1 -Action keys    -Keys '^z'                # SendKeys syntax
.\releng\qa\eclipse-qa.ps1 -Action close   -Force                    # discard unsaved edits
```

- `install` replaces the BPMN Studio features in one p2 transaction, so a local
  `1.0.0.qualifier` build can replace a newer release. Only the local repository is used.
- `shot`, `click` and `type` run in the background through `PrintWindow` and posted window
  messages, so they never steal focus; you can keep working while QA runs. `shot` also
  captures the bpmn-js canvas (Edge WebView2), which SWT's own `GC` capture cannot see.
  Coordinates are pixels in the image `shot` saves. Only `keys` brings the window to the front.
- `launch` starts a new instance; close the running one first, or the workspace is locked.
- `launch -DebugPort 9333` opens the canvas to the Chrome DevTools protocol on 127.0.0.1.
  `http://127.0.0.1:9333/json` lists the pages; attach to "BPMN Studio Canvas" to see
  uncaught script errors. A canvas that stays empty with no message is usually one.
- Screenshots for a PR: light and dark theme (**Window > Preferences > General >
  Appearance**), 100% and 200% display scaling.
