# Releasing

This page describes how a release is versioned, tagged and published. The process is defined by [`.github/workflows/release.yml`](../../.github/workflows/release.yml) and [`releng/publish-p2-site.sh`](../../releng/publish-p2-site.sh). A release is produced by pushing a tag. Nobody builds or uploads artifacts by hand.

## Versioning

- Releases use the form `X.Y.Z` (semantic versioning). The release tag is `vX.Y.Z`.
- The repository keeps the development version. The root `pom.xml` and the bundle manifests use `1.1.0-SNAPSHOT` and `1.1.0.qualifier`. The release workflow sets the release version in the build. The version change is never committed.
- The workflow reads the version from the tag. The tag must match the pattern `v[0-9]+.[0-9]+.[0-9]+`. A tag such as `v1.2.0-rc1` does not start the workflow.
- The CLI module takes its version from the `revision` property. The workflow passes `-Drevision=X.Y.Z` to it.
- Before you tag, move the entries under `## [Unreleased]` in [CHANGELOG.md](../../CHANGELOG.md) to a new version heading with the release date, and update the compare links at the bottom of the file. This step is a maintainer convention, not something the workflow checks.

## Creating a release

1. Make sure `main` is green in [build.yml](building.md#continuous-integration).
2. Update `CHANGELOG.md` as described above, and merge the change.
3. Create and push the tag:

   ```bash
   git tag v1.2.0
   git push origin v1.2.0
   ```

4. Follow the **Release** workflow in the GitHub Actions tab. The `concurrency` group `release` runs one release at a time, and it does not cancel a run in progress.

## What the workflow does

The job `release` runs on `ubuntu-latest` with Temurin 21 and Node 22.

| Step | What it does |
|---|---|
| Resolve release version | Sets `version` to the tag without the `v`, `pages_url` to `https://<owner>.github.io/<repo>`, and `tycho` to the Tycho version in `pom.xml`. |
| Build renderer bundle | `npm ci` and `npm run build` in `plugins/com.bpmnstudio.renderer/frontend`. |
| Set release version | `tycho-versions-plugin:set-version -DnewVersion=X.Y.Z`. This runs in CI only. |
| Build, test and package | `./mvnw clean install` with `tycho.scmUrl` set to this repository. If PGP signing is configured, it also runs with `-Psign`. |
| jBPM tests | `tests/com.bpmnstudio.jbpm.integration` with `-Dbpmnstudio.version=X.Y.Z`. |
| CLI | `tools/bpmn-studio-cli` with `clean verify`, `-Dbpmnstudio.version=X.Y.Z` and `-Drevision=X.Y.Z`. |
| Stage update site | Clones the `gh-pages` branch (or creates it), runs `releng/publish-p2-site.sh`, and pushes the commit `Publish BPMN Studio X.Y.Z update site`. |
| Cloudflare mirror | Runs only when both Cloudflare secrets are set. It deploys the same site to Cloudflare Pages. |
| GitHub release | Runs `gh release create` for the tag, with the notes shown below and the assets listed in the next section. |

The compatibility tests for Activiti and Flowable run in the `build.yml` workflow, not in the release workflow.

### PGP signing

The `-Psign` profile in [`repository/pom.xml`](../../repository/pom.xml) signs the p2 artifacts with the Bouncy Castle signer.

- If the secret `PGP_SECRET_KEY` is set, the workflow writes it to a file under `$RUNNER_TEMP` with a restrictive umask, passes the file path to the build, and deletes the file afterwards. The secret value is never printed.
- The passphrase comes from the secret `PGP_PASSPHRASE`, exposed to Maven as `MAVEN_GPG_PASSPHRASE`.
- If `PGP_SECRET_KEY` is not set, the workflow emits a warning and publishes unsigned artifacts. Eclipse warns about unsigned content during installation.
- The public key for verifying signatures is in the repository at [`releng/signing-key.asc`](../../releng/signing-key.asc).

### Secrets and variables

The names below are the only configuration the workflow reads. Each optional item disables only its own step when missing.

| Name | Kind | Purpose |
|---|---|---|
| `PGP_SECRET_KEY` | Secret | ASCII-armored PGP secret key for signing |
| `PGP_PASSPHRASE` | Secret | Passphrase of that key |
| `CLOUDFLARE_API_TOKEN` | Secret | Token with the "Cloudflare Pages: Edit" permission |
| `CLOUDFLARE_ACCOUNT_ID` | Secret | Cloudflare account id |
| `CLOUDFLARE_PAGES_PROJECT` | Variable | Pages project name. Default: `bpmn-studio` |

The workflow's header comment documents the same names. Set them under **Settings > Secrets and variables > Actions**.

## Update site layout

`releng/publish-p2-site.sh <built-p2-dir> <site-dir> <version> [site-base-url]` stages the built repository into the `gh-pages` branch. The script refuses versions that are not `X.Y.Z`, and it refuses a build directory that has no p2 metadata.

```text
<site>/
  index.html                   landing page with install instructions and the list of versions
  .nojekyll                    disables Jekyll on GitHub Pages
  updates/
    X.Y.Z/                     immutable p2 repository for each release (existing versions are kept)
    latest/                    copy of the version being published
    compositeContent.xml       p2 composite of all X.Y.Z directories, ascending
    compositeArtifacts.xml     p2 composite of the artifact repositories
    p2.index                   tells p2 to read the composite files
```

- The URL to install from is `https://<owner>.github.io/<repo>/updates/latest/`. It is the URL in the release notes and in the landing page.
- A pinned URL is `updates/X.Y.Z/`.
- The composite at `updates/` lists every released version, so users can choose an older one.
- Re-running the script for the same version replaces that version's directory and `latest`.

## GitHub release assets

The release is created from the tag with these assets:

| Asset | Source |
|---|---|
| `com.bpmnstudio.repository-X.Y.Z.zip` | Offline p2 repository, for **Add... > Archive...** in Eclipse |
| `com.bpmnstudio.repository-X.Y.Z.zip.sha256` | SHA-256 checksum of the zip, written by the antrun step in `repository/pom.xml` |
| `bpmn-studio-sbom.json` and `bpmn-studio-sbom.xml` | CycloneDX software bill of materials, generated by `cyclonedx-maven-plugin` |
| `bpmn-studio-cli-X.Y.Z.jar` | Shaded CLI validator for CI |

The release notes state the install URL and the CLI usage with the `--format junit` option. The notes are written by the workflow, so edit the release on GitHub if they need a change.

## Post-release checks

These checks are a suggested procedure for the maintainer. They are not steps in the workflow.

1. Confirm that the workflow run succeeded and that the release has all five assets.
2. Compare the hash in `com.bpmnstudio.repository-X.Y.Z.zip.sha256` with the hash of the downloaded zip, for example with `Get-FileHash` in PowerShell.
3. Check that `https://<owner>.github.io/<repo>/updates/latest/` and `https://<owner>.github.io/<repo>/updates/compositeContent.xml` are reachable.
4. If the Cloudflare mirror is configured, check the same paths on the Pages domain given in the release notes.
5. In a separate Eclipse installation (see [releng/qa/README.md](../../releng/qa/README.md)), install BPMN Studio from the `latest` URL and open one of the files in `examples/diagrams/`.
6. Run `java -jar bpmn-studio-cli-X.Y.Z.jar --help` to confirm that the jar starts on Java 21.
