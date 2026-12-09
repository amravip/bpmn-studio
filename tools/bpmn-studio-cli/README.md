# bpmn-studio-cli

A headless validator for CI pipelines. It applies the same XSD, core and runtime rules as the editor to `.bpmn` and `.bpmn2` files, and writes a text, JSON or JUnit report.

## Key entry points

- `BpmnStudioCli` ([`src/main/java/com/bpmnstudio/cli/BpmnStudioCli.java`](src/main/java/com/bpmnstudio/cli/BpmnStudioCli.java)): the entry point and the exit codes.
- `CliOptions`: `--runtime`, `--fail-on`, `--format`, `--output`, `--list-runtimes`, `--help`.
- `RuntimeCatalog` and `PluginXmlScanner`: discover runtimes from the `plugin.xml` files copied into the jar. The CLI does not name engine classes.

Usage:

```text
java -jar bpmn-studio-cli-<version>.jar validate [options] <file-or-dir>...
```

Exit codes: 0 when no issue reaches the `--fail-on` threshold, 1 when one does, 2 for usage errors.

## Build and test

This is a plain Maven module outside the Tycho reactor. Build the reactor first, then run:

```bash
./mvnw -f tools/bpmn-studio-cli/pom.xml clean verify
```

This runs the unit tests, shades the jar into `target/bpmn-studio-cli-<version>.jar`, and runs `BpmnStudioCliIT` against that jar. See [building.md](../../docs/developer/building.md).

## Reference

See [components.md](../../docs/developer/components.md#toolsbpmn-studio-cli). The release asset is described in [releasing.md](../../docs/developer/releasing.md).
