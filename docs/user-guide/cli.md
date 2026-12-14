# Command-line validator

This page describes `bpmn-studio-cli`, the headless validator that runs the same checks as the editor in a build pipeline or on the command line. It covers the download, the command and its options, the exit codes, the report formats, and examples for CI systems.

## Requirements and download

The validator needs Java 21 or newer and does not need Eclipse.

Download `bpmn-studio-cli-<version>.jar` from the assets of a release on the [GitHub Releases page](https://github.com/amravip/bpmn-studio/releases). The current version is 1.1.1, so the file is `bpmn-studio-cli-1.1.1.jar`. Verify the download as described in [Verify a release](installation.md#verify-a-release).

The jar contains the Generic, Activiti, Flowable and jBPM runtimes. To list them, run:

```bash
java -jar bpmn-studio-cli-1.1.1.jar --list-runtimes
```

The output has one runtime per line, as an identifier, a tab, and a name:

```text
com.bpmnstudio.runtime.activiti	Activiti 5.x - 9.x
com.bpmnstudio.runtime.flowable	Flowable 6.x - 8.x
com.bpmnstudio.runtime.generic	Generic BPMN 2.0
com.bpmnstudio.runtime.jbpm.7	jBPM 7.74.1.Final
```

Use these identifiers with `--runtime`. A short name also works, for example `jbpm`, `flowable`, `activiti` or `sample`, as long as it identifies exactly one runtime. Matching is case-insensitive, so `Flowable` and `FLOWABLE` are accepted too. An unknown or ambiguous value exits with code 2 and lists the valid ids and short names.

## Synopsis

```text
java -jar bpmn-studio-cli-<version>.jar validate [options] <file-or-dir>...
java -jar bpmn-studio-cli-<version>.jar --list-runtimes
java -jar bpmn-studio-cli-<version>.jar --help
```

The command is `validate`. It takes one or more files or directories. Each option can be written as `--option value` or `--option=value`.

## Options

| Option | Values | Default | Meaning |
|---|---|---|---|
| `--runtime` | A runtime identifier, a short name such as `jbpm`, `auto`, or `generic` | `auto` | The engine profile to use for every file. `auto` detects the profile of each file from its content. `generic` is the same as `com.bpmnstudio.runtime.generic`. A short name is the segment that follows `com.bpmnstudio.runtime.` in the identifier, and must match exactly one runtime. |
| `--fail-on` | `error`, `warning`, `never` | `error` | The lowest severity that makes the run fail. `never` reports the problems but never fails the run. |
| `--format` | `text`, `json`, `junit` | `text` | The report format. See [Report formats](#report-formats). |
| `--output` | A file path | Standard output | Writes the report to a file. The standard output then shows only the summary line. |
| `--list-runtimes` | None | | Prints the runtime identifiers and names, and exits. |
| `-h`, `--help` | None | | Prints the usage text, and exits. |

Values are case-insensitive for `--fail-on` and `--format`.

## Inputs

Each input is a file or a directory.

- A file is validated whatever its extension is.
- A directory is searched recursively for files whose names end in `.bpmn` or `.bpmn2`. The search skips directories named `target`, `node_modules` and `.git`, and it does not follow symbolic links.
- A file given twice with the same path is validated once.

The run fails with a usage error when an input does not exist or cannot be read, or when no `.bpmn` or `.bpmn2` file is found.

Files larger than the parser's size limit, and files that are not well-formed XML, are reported as errors with the rule ids `cli.file.parseError`. A file that cannot be read is reported with `cli.file.readError`.

## Exit codes

| Code | Meaning |
|---|---|
| `0` | No problem reaches the `--fail-on` threshold. |
| `1` | At least one file has a problem at or above the threshold. |
| `2` | Usage error, an unreadable path, no input files, or a report that cannot be written. |

The threshold is applied per file: a file fails when it has a problem at or above the threshold. The run fails when any file fails.

| `--fail-on` | Fails on |
|---|---|
| `error` | Errors |
| `warning` | Errors and warnings |
| `never` | Nothing. The exit code is `0` even when errors are reported. |

Usage errors are printed to the standard error output. Errors in the command-line arguments are followed by the usage text.

## Report formats

### Text

The default format prints one line per problem, followed by the summary line.

```text
models/order.bpmn:end1: ERROR core.endEvent.outgoingFlow End event 'end1' cannot have an outgoing sequence flow ('flow7').
Checked 3 file(s): 1 error(s), 0 warning(s), 0 info(s); 1 file(s) at or above fail-on=error: FAILED
```

Each problem line has the form `path[:elementId]: SEVERITY ruleId message`. The element ID is omitted when a problem is not tied to an element.

### JSON

The JSON format lists each file with its runtime and problems, and a summary.

```json
{
  "files": [
    {
      "path": "models/order.bpmn",
      "runtime": "com.bpmnstudio.runtime.generic",
      "issues": [
        {"severity": "ERROR", "ruleId": "core.endEvent.outgoingFlow", "elementId": "end1", "message": "..."}
      ]
    }
  ],
  "summary": {"files": 3, "errors": 1, "warnings": 0, "infos": 0, "failedFiles": 1, "failOn": "error", "status": "failed"}
}
```

The `runtime` value is `null` for a file that could not be parsed. The `status` value is `passed` or `failed`.

### JUnit XML

The JUnit format writes one `testsuite` named `bpmn-studio-cli`, with one `testcase` per file. A file at or above the threshold has a `failure` element with the message `<count> issue(s) at or above <threshold>`. Test-report viewers in CI systems display these results as failed tests.

## Examples

Validate a directory and fail on errors:

```bash
java -jar bpmn-studio-cli-1.1.1.jar validate models/
```

Fail on warnings as well, and write a JUnit report for the CI server:

```bash
java -jar bpmn-studio-cli-1.1.1.jar validate --fail-on warning --format junit --output bpmn-report.xml models/
```

Validate one file against the Activiti profile:

```bash
java -jar bpmn-studio-cli-1.1.1.jar validate --runtime com.bpmnstudio.runtime.activiti processes/approval.bpmn
```

## CI examples

The examples download the release jar, validate the `models` folder, and publish a JUnit report. Replace `1.1.1` with the version you use. Each example expects the files to be in the `models` folder of the repository.

### GitHub Actions

```yaml
name: Validate BPMN

on: [push, pull_request]

jobs:
  validate-bpmn:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'

      - name: Download the BPMN Studio validator
        run: |
          curl -fsSL -o bpmn-studio-cli.jar \
            https://github.com/amravip/bpmn-studio/releases/download/v1.1.1/bpmn-studio-cli-1.1.1.jar

      - name: Validate BPMN files
        run: java -jar bpmn-studio-cli.jar validate --format junit --output bpmn-report.xml models/

      - name: Upload the report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: bpmn-report
          path: bpmn-report.xml
```

### GitLab CI

```yaml
validate-bpmn:
  image: eclipse-temurin:21-jre
  script:
    - curl -fsSL -o bpmn-studio-cli.jar https://github.com/amravip/bpmn-studio/releases/download/v1.1.1/bpmn-studio-cli-1.1.1.jar
    - java -jar bpmn-studio-cli.jar validate --format junit --output bpmn-report.xml models/
  artifacts:
    when: always
    reports:
      junit: bpmn-report.xml
```

### Jenkins (declarative pipeline)

This example requires the JUnit plug-in for the `junit` step.

```groovy
pipeline {
    agent any
    stages {
        stage('Validate BPMN') {
            steps {
                sh 'curl -fsSL -o bpmn-studio-cli.jar https://github.com/amravip/bpmn-studio/releases/download/v1.1.1/bpmn-studio-cli-1.1.1.jar'
                sh 'java -jar bpmn-studio-cli.jar validate --format junit --output bpmn-report.xml models/'
            }
            post {
                always {
                    junit 'bpmn-report.xml'
                }
            }
        }
    }
}
```

## See also

- [Validation](validation.md) lists the rules that the validator applies.
- [Installation](installation.md#verify-a-release) describes how to verify a download.
- [Known limitations](known-limitations.md) lists current constraints.
