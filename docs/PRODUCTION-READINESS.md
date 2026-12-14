# Production readiness

This page records the production readiness of BPMN Studio for Eclipse: what has been verified, how, and what is still open. It is updated with each release.

Status as of release 1.1.1 (2026-12-14).

## Summary

BPMN Studio 1.1.1 is released, signed and installable from the public update site. The build and every automated test suite pass on Windows, Linux and macOS, and files saved for Activiti and Flowable are parsed successfully by the real engine converters. The remaining open items are the Eclipse Marketplace listing, visual checks on Linux and macOS, and feedback from real users. The product issues found after 1.1.0 are fixed in 1.1.1.

| Status | Meaning |
|---|---|
| Done | Implemented and verified as described in the Evidence column |
| Partial | Implemented, but verification is incomplete |
| Open | Not done yet |

## Release and distribution

| Area | Status | Evidence |
|---|---|---|
| Versioned release | Done | Tag `v1.1.1`, [GitHub release](https://github.com/amravip/bpmn-studio/releases/tag/v1.1.1) built by the release workflow |
| Public p2 update site | Done | `https://amravip.github.io/bpmn-studio/updates/latest/`, with a composite site that keeps 1.0.0, 1.0.1, 1.1.0 and 1.1.1 |
| Signed artifacts | Done | All 14 published artifacts carry PGP signatures; public key in [`releng/signing-key.asc`](../releng/signing-key.asc) |
| Checksums and SBOM | Done | SHA-256 for the repository archive; CycloneDX SBOM in JSON and XML attached to the release |
| Clean install from the public site | Done | Installed 1.1.0 from the update site into a clean Eclipse 2026-09 and opened the example diagrams |
| Eclipse Marketplace listing | Partial | [Listing](https://marketplace.eclipse.org/content/bpmn-studio) submitted with the text, logo and screenshots in [`docs/marketplace`](marketplace/listing.md); awaiting moderation |

## Automated verification

| Area | Status | Evidence |
|---|---|---|
| Continuous integration | Done | [Build workflow](../.github/workflows/build.yml) on Windows, Linux and macOS for every push to `main` |
| OSGi unit and integration tests | Done | 174 tests in [`tests/com.bpmnstudio.tests`](../tests/com.bpmnstudio.tests), all passing |
| Activiti and Flowable compatibility | Done | 65 tests in [`tests/com.bpmnstudio.engine.compat`](../tests/com.bpmnstudio.engine.compat), each run against Activiti 5.22.0, 6.0.0 and 9.0.0 and Flowable 6.0.0 and 8.0.0 |
| jBPM engine execution | Done | Saved files compiled and executed by jBPM 7.74.1.Final in [`tests/com.bpmnstudio.jbpm.integration`](../tests/com.bpmnstudio.jbpm.integration) |
| Command-line validator | Done | Unit tests plus an integration test against the packaged jar in [`tools/bpmn-studio-cli`](../tools/bpmn-studio-cli) |
| Zero-loss XML round trip | Done | Byte-identical save of unchanged files and preservation of vendor content are covered by the OSGi tests |

## Functional and manual verification

| Area | Status | Evidence |
|---|---|---|
| Editing, properties and validation on Windows | Done | Manual visual QA on Windows 11 with Eclipse 2026-09 |
| Undo and redo | Done | Ctrl+Z and Ctrl+Y verified in the released build: a rename is undone and redone, and undo clears the unsaved state |
| Light and dark Eclipse themes | Done | The canvas follows the Eclipse theme; verified with the Eclipse dark theme on Windows |
| Linux and macOS | Partial | Builds and tests pass in CI; no manual visual check of the editor yet |
| HiDPI displays | Partial | Spot-checked on Windows only |
| Accessibility | Open | Keyboard-only use and screen readers have not been assessed |

## Quality attributes

| Area | Status | Evidence |
|---|---|---|
| Security hardening | Done | Hardened XML parsing (no DTDs or external entities, size and depth limits), offline canvas with a content security policy, no execution of scripts, expressions, `.wid` handlers or user classes. See [SECURITY.md](../SECURITY.md) |
| Independent security review | Open | No third-party review has been done |
| Performance | Done | Element lookup on a 5,000-node document takes about 37 ms; full validation of a 1,000-node diagram takes 11 to 37 ms |
| Documentation | Done | [User guide](user-guide/README.md), [developer guide](developer/README.md), component READMEs, [CHANGELOG](../CHANGELOG.md), [CONTRIBUTING](../CONTRIBUTING.md) |

## Product issues fixed in 1.1.1

These issues were found after the 1.1.0 release and are fixed in 1.1.1.

| Issue | Impact | Status |
|---|---|---|
| Custom tasks from `.wid` files are shared across projects in one Eclipse session | Tasks of one project can be offered in another project's diagrams until restart | Fixed in 1.1.1 |
| A `.wid` file deleted while no BPMN editor is open is not forgotten | Its custom tasks remain until Eclipse is restarted | Fixed in 1.1.1 |
| The new diagram wizard proposes the engine in a different order from the editor (project, last choice, workspace) | The proposed engine can differ from the one the editor would detect; the user can change it in the wizard | Fixed in 1.1.1 |
| The command-line `--runtime` option accepts only full runtime ids | Short names such as `jbpm` are rejected; `--list-runtimes` shows the valid ids | Fixed in 1.1.1 |

## Open items before wide adoption

1. Complete Eclipse Marketplace moderation of the listing.
2. Check the editor visually on Linux and macOS.
3. Run a beta with real Activiti, Flowable and jBPM users and act on their feedback.
4. Assess keyboard accessibility.
