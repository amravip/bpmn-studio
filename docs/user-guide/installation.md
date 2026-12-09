# Installing BPMN Studio

This page describes the requirements for BPMN Studio for Eclipse, how to install it from the update site or from a release archive, how to verify a release, and how to update or remove it.

## Requirements

| Item | Supported |
|---|---|
| Eclipse IDE | 2025-03 or newer (tested through 2026-09) |
| Java | 21 or newer |
| Operating systems | Windows, Linux, macOS |
| Embedded canvas | Microsoft Edge WebView2 on Windows, WebKitGTK on Linux, WKWebView on macOS (provided by the operating system) |

The diagram canvas runs in the web view that the operating system provides. On Windows 11, WebView2 is built in. On Linux, install the WebKitGTK runtime that your distribution provides. If the canvas cannot start, see [Troubleshooting](troubleshooting.md#the-diagram-canvas-is-blank).

## Features

BPMN Studio is distributed as five Eclipse features. The **Core Modeler** feature is required. The others are optional and you install only the engine profiles you use.

| Feature | Label in Eclipse | Required | Provides |
|---|---|---|---|
| `com.bpmnstudio.feature.core` | **BPMN Studio — Core Modeler** | Yes | Editor, canvas, properties panel, validation, and the Generic BPMN 2.0 profile |
| `com.bpmnstudio.feature.activiti` | **BPMN Studio — Activiti Runtime Extension** | No | Activiti 5.x - 9.x profile |
| `com.bpmnstudio.feature.flowable` | **BPMN Studio — Flowable Runtime Extension** | No | Flowable 6.x - 8.x profile |
| `com.bpmnstudio.feature.jbpm` | **BPMN Studio — jBPM Runtime Extension (7.74.1.Final)** | No | jBPM 7.74.1.Final profile, including `.wid` work item definitions |
| `com.bpmnstudio.feature.sdk` | **BPMN Studio — Runtime Extension SDK & Sample Runtime** | No | Runtime extension SDK and a sample runtime for developers |

Each optional feature requires the Core Modeler feature. Without an engine feature, a file is handled by the Generic BPMN 2.0 profile.

## Install from the update site

1. In Eclipse, open **Help > Install New Software...**.
2. In **Work with**, enter the following address and press Enter:

   ```text
   https://amravip.github.io/bpmn-studio/updates/latest/
   ```

3. Select **BPMN Studio — Core Modeler**, and the runtime extensions you need.
4. Click **Next**, review the list, and click **Next** again.
5. Accept the license terms and click **Finish**.
6. If Eclipse shows a trust dialog for the signing key, check that its fingerprint matches the value in [Verify a release](#verify-a-release). Then accept it.
7. Restart Eclipse when prompted.

## Install from the Eclipse Marketplace

BPMN Studio will be available from the Eclipse Marketplace once the listing is published. Until then, use the update site or the release archive.

## Install offline from a release archive

Use this method on machines without access to the update site.

1. Open the [GitHub Releases page](https://github.com/amravip/bpmn-studio/releases) and download `com.bpmnstudio.repository-<version>.zip` and its `.sha256` file for the version you want.
2. Verify the archive as described in [Verify a release](#verify-a-release).
3. In Eclipse, open **Help > Install New Software...**.
4. Click **Add...**, then **Archive...**, and select the zip file. Do not extract the archive.
5. Select the features you need, and complete the wizard as in the online steps.
6. Restart Eclipse when prompted.

The release also attaches a CycloneDX software bill of materials (`bpmn-studio-sbom.json` and `bpmn-studio-sbom.xml`) and the command-line validator `bpmn-studio-cli-<version>.jar`. The validator does not need Eclipse. See [Command-line validator](cli.md).

## Verify a release

Releases are published with a SHA-256 checksum, and the contents of the update site are PGP-signed.

### Check the SHA-256 checksum

1. Compute the hash of the downloaded zip file with one of the following commands.

   ```powershell
   certutil -hashfile com.bpmnstudio.repository-<version>.zip SHA256
   ```

   ```bash
   sha256sum com.bpmnstudio.repository-<version>.zip    # Linux
   shasum -a 256 com.bpmnstudio.repository-<version>.zip # macOS
   ```

2. Compare the printed value with the value in the `.sha256` file from the same release. The values must match exactly.

### Check the PGP key

The public key used to sign the release is [`releng/signing-key.asc`](https://github.com/amravip/bpmn-studio/blob/main/releng/signing-key.asc) in the repository. Its fingerprint is:

```text
F896 9F23 770B 4B48 93F9  58FD D0A8 A0D9 DCD1 AF8C
```

To print the fingerprint of the key file, run the following command in a clone of the repository:

```bash
gpg --show-keys releng/signing-key.asc
```

Compare the fingerprint in the trust dialog with this value. If they differ, do not accept the key.

## Update

To update an installation from the update site, open **Help > Check for Updates**. Eclipse installs the newer version of the BPMN Studio features it finds.

To update from an offline archive, add the new archive with **Help > Install New Software... > Add... > Archive...**, and install the newer features.

## Uninstall

1. Open **Help > About Eclipse IDE**, and click **Installation Details**.
2. On the **Installed Software** tab, select the BPMN Studio features to remove.
3. Click **Uninstall...**, and restart Eclipse when prompted.

Uninstalling does not delete your `.bpmn` and `.bpmn2` files.

## See also

- [Getting started](getting-started.md) creates your first diagram.
- [Troubleshooting](troubleshooting.md) covers installation and canvas problems.
- [Known limitations](known-limitations.md) lists current constraints.
