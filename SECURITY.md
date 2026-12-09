# Security policy

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.1.x   | Yes       |
| 1.0.x   | No. Update to 1.1.x. |

## Reporting a vulnerability

Do not report security problems in public GitHub issues or pull requests.

Report them privately through GitHub private vulnerability reporting:

1. Open the repository's **Security** tab.
2. Choose **Report a vulnerability**.
3. Describe the problem, the BPMN Studio version, the Eclipse version and operating system, and
   a minimal `.bpmn` file or steps that reproduce it.

Keep the conversation in the private advisory thread until a fix is published.

## Security measures in BPMN Studio

These are the measures the plug-in applies to files it opens and to its own runtime. They are
described in more detail in [ADR-003](docs/ADR-003-xml-preservation-strategy.md) and
[docs/developer/architecture.md](docs/developer/architecture.md).

- **Hardened XML parsing.** All BPMN XML is parsed by `XmlSecurity`, which disables DOCTYPE
  declarations, external general and parameter entities, external DTD and schema loading, XInclude
  and entity expansion, and enables secure processing. Input is capped at 25 MiB and element nesting at
  128 levels before a model is activated.
- **No execution of workspace content.** Modeling and workspace scanning never run scripts,
  expressions, jBPM `.wid` handlers or user classes. The jBPM `.wid` reader is a data-only parser.
  Java class names in a diagram are checked by name against the build path, not loaded or executed.
- **Offline, restricted renderer.** The diagram canvas is bundled inside the plug-in and loads no
  network resources. The embedded browser only navigates to `about:blank` and to files under the
  extracted asset directory. The canvas page sets a Content Security Policy that allows only `self`
  scripts, styles, images and fonts (`default-src 'none'`).
- **Sanitized output.** Exported SVG is sanitized by `XmlSecurity.sanitizeSvg`, and HTML text is
  escaped by `XmlSecurity.escapeHtml`.
- **Signed, traceable releases.** Release artifacts can be PGP-signed. Each release has a SHA-256
  checksum and a CycloneDX software bill of materials (SBOM). See
  [docs/developer/releasing.md](docs/developer/releasing.md).

Verify a downloaded offline repository archive against its `.sha256` file before you install it.
