# repository

The Tycho p2 repository project. It builds the update site from the five features, the offline archive with its SHA-256 checksum, and the CycloneDX software bill of materials (SBOM).

## Key entry points

- [`pom.xml`](pom.xml): the `eclipse-repository` build, the checksum step, the SBOM step, and the `sign` profile.
- [`category.xml`](category.xml): the categories `bpmnstudio.core`, `bpmnstudio.runtimes` and `bpmnstudio.sdk`, and the five features.

## Build

Build the reactor from the repository root, with the frontend built first ([building.md](../docs/developer/building.md)):

```bash
./mvnw clean install
```

Outputs are written to `repository/target/`:

- `repository/` (the p2 site)
- `com.bpmnstudio.repository-<version>.zip` and `.zip.sha256`
- `bpmn-studio-sbom.json` and `bpmn-studio-sbom.xml`

To sign the artifacts, add `-Psign -Dtycho.pgp.signer.bc.secretKeys=<path to a file with the ASCII-armored secret key>`. Do not commit the key.

## Reference

See [components.md](../docs/developer/components.md#repository). The publication steps are in [releasing.md](../docs/developer/releasing.md).
