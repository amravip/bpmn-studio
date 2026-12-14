# Components

This is the reference for every module in the repository. For each module it gives the purpose, the bundle identity, whether its packages are public or internal, the key classes, the extension points it declares or uses, its dependencies, the feature that ships it, and its tests.

Read [architecture.md](architecture.md) first for how the modules fit together.

**Reading the API column.** The OSGi manifests of this project declare every package in `Export-Package` with version `1.1.0` and carry no `x-internal` or `x-friends` marker. The "API" column therefore reflects intent, not a bundle-level enforcement. A package is listed as *SPI* when it is the documented extension contract, and as *internal* when it exists to support the bundle's own features.

**Extension point status.** A point is *implemented* when a bundle declares an extension for it. A point is *reserved* when it is declared but BPMN Studio does not read it yet. The reserved points are described in [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md).

## Contents

| Area | Modules |
|---|---|
| Model and SPI | [com.bpmnstudio.core](#combpmnstudiocore), [com.bpmnstudio.runtime.api](#combpmnstudioruntimeapi) |
| Engine runtimes | [com.bpmnstudio.runtime.activitifamily](#combpmnstudioruntimeactivitifamily), [com.bpmnstudio.runtime.activiti](#combpmnstudioruntimeactiviti), [com.bpmnstudio.runtime.flowable](#combpmnstudioruntimeflowable), [com.bpmnstudio.runtime.jbpm](#combpmnstudioruntimejbpm) |
| Canvas and workbench | [com.bpmnstudio.renderer](#combpmnstudiorenderer), [com.bpmnstudio.ui](#combpmnstudioui) |
| Examples | [com.bpmnstudio.runtime.sample](#combpmnstudioruntimesample), [examples/diagrams](#examplesdiagrams) |
| Packaging | [Features](#features), [repository](#repository), [releng/target-platform](#relengtarget-platform) |
| Tools and tests | [tools/bpmn-studio-cli](#toolsbpmn-studio-cli), [tests/com.bpmnstudio.tests](#testscombpmnstudiotests), [tests/com.bpmnstudio.jbpm.integration](#testscombpmnstudiojbpmintegration), [tests/com.bpmnstudio.engine.compat](#testscombpmnstudioenginecompat), [releng/qa](#relengqa) |

Source links below are relative to this file (`docs/developer/`).

---

## com.bpmnstudio.core

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.core`](../../plugins/com.bpmnstudio.core) |
| Bundle | `com.bpmnstudio.core` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | The authoritative BPMN model: the DOM-backed document, undoable commands, XML security and preservation, the property model used by the editor and runtimes (including `TextHints.expression`, `ExpressionVariables` and the condition-language suggestions), validation and templates. |
| API | Exported packages `command`, `layout`, `model`, `properties`, `template`, `validation`, `xml`. Runtime bundles use these types as the model API. |
| Requires | `org.eclipse.core.runtime` 3.29.0 |
| Shipped in | Feature `com.bpmnstudio.feature.core` |
| Extension points | None declared or used. |

Key classes:

- [`BpmnDocument`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/model/BpmnDocument.java): load, DOM access, original bytes, `toBytes()`, graphical sync, element lookup.
- [`CommandStack`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/command/CommandStack.java) and [`ICommand`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/command/ICommand.java): undo and redo. Command classes in the same package include `SetAttributeCommand`, `RenameIdCommand`, `SetDocumentationCommand`, `SetFlowConditionCommand`, `ApplyGraphicalSyncCommand`, `SnapshotCommand` and `CompositeCommand`.
- [`properties`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/properties): `PropertySection`, `PropertyField` (text, expression, class, table and choice fields), `BpmnPropertySections`, `ExtensionElements`, `VendorNamespace`, `ElementEditCommand`, `DocumentEditCommand`, `AddRootElementCommand`, `RemoveRootElementCommand`, `TimerExpressions`, `ProcessCatalog`.
- [`xml`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/xml): [`XmlSecurity`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/xml/XmlSecurity.java) (hardened parsing, SVG sanitizer, HTML escaping), [`XmlPreservationMerger`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/xml/XmlPreservationMerger.java), `DomWriter`, `SourceFormatting`, `BpmnNamespaces`, `LossySerializationException`.
- [`validation`](../../plugins/com.bpmnstudio.core/src/com/bpmnstudio/core/validation): `IBpmnValidator`, `BpmnSchemaValidator` (offline XSD), `CoreBpmnValidator`, `ValidationIssue`, `ValidationSeverity`, `ValidationCategory`.
- `layout/DiagramLayoutGenerator` (generate or repair diagram interchange data) and `template/BpmnTemplates` (starter diagrams).
- Bundled resources: `schemas/` holds the OMG XSD files (`BPMN20.xsd`, `BPMNDI.xsd`, `DC.xsd`, `DI.xsd`, `Semantic.xsd`). They are listed in `bin.includes`.

Tests: `tests/com.bpmnstudio.tests`, including `XmlSecurityAndPreservationTest`, `MinimalDiffSaveTest`, `SnapshotCommandTest`, `PropertyEditingTest`, `TimerExpressionsTest`, `ConditionRulesTest`, `GatewayBranchesTest`, `ValidationScalingTest` and `CommandAndValidationTest`.

---

## com.bpmnstudio.runtime.api

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.runtime.api`](../../plugins/com.bpmnstudio.runtime.api) |
| Bundle | `com.bpmnstudio.runtime.api` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | The engine-neutral SPI for target runtimes, the registry that resolves the active runtime, and the generic fallback. `ITargetRuntime.getExpressionVariables` and `getConditionLanguages` are default methods that feed the expression editor and condition-language fields. |
| API | **SPI.** Exported package `com.bpmnstudio.runtime.api`. The contract is documented in [RUNTIME-EXTENSIONS.md](../RUNTIME-EXTENSIONS.md). |
| Requires | `org.eclipse.core.runtime` 3.29.0, `com.bpmnstudio.core` 1.1.0 |
| Shipped in | Feature `com.bpmnstudio.feature.core` |
| Extension points | **Implemented:** `com.bpmnstudio.runtime.api.targetRuntime` ([schema](../../plugins/com.bpmnstudio.runtime.api/schema/targetRuntime.exsd)). Each `runtime` element requires `id`, `name` and `class`. **Reserved:** `modelExtension`, `modelEnablement`, `paletteContribution`, `customTask`, `propertyProvider`, `diagramBehavior`, `validator`, `quickFix`, `resourceResolver` and `importExport` ([schema](../../plugins/com.bpmnstudio.runtime.api/schema/extensionGeneric.exsd)). BPMN Studio does not read the reserved points. |

Key classes:

- [`ITargetRuntime`](../../plugins/com.bpmnstudio.runtime.api/src/com/bpmnstudio/runtime/api/ITargetRuntime.java): `getId`, `getName`, `getEngineVersionRange` and `getDescription` are required. The other methods have defaults: `getVendorNamespaces`, `detect`, `getCapabilities`, `getPropertyDescriptors`, `getPropertySections`, `getClassReferences`, `getCustomTasks`, `getPaletteEntries`, `getValidators`, `getQuickFixes` and `onProjectResource`/`forgetProjectResource`. Two per-project methods were added for declarative resources: `getCustomTasks(String resourceScope)` returns the built-in tasks plus the tasks of resources whose name starts with the scope (the editor passes `"/<projectName>/"`), and `forgetProjectResources(String resourceScope)` forgets every resource under that scope. Both default to the unscoped behaviour, so runtimes that keep no per-resource state need no change.
- [`RuntimeRegistry`](../../plugins/com.bpmnstudio.runtime.api/src/com/bpmnstudio/runtime/api/RuntimeRegistry.java): loads runtimes from the extension registry, resolves the active runtime, runs `validateAll`.
- [`GenericBpmnRuntime`](../../plugins/com.bpmnstudio.runtime.api/src/com/bpmnstudio/runtime/api/GenericBpmnRuntime.java): the fallback profile.
- Descriptors and results: `RuntimeDetectionResult`, `CapabilityLevel`, `ClassReference`, `CustomTaskDescriptor`, `PaletteEntryDescriptor`, `PropertyDescriptor`, and the `IQuickFix` interface.

Tests: `RuntimeFrameworkAndProfilesTest` in `tests/com.bpmnstudio.tests`.

---

## com.bpmnstudio.runtime.activitifamily

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.runtime.activitifamily`](../../plugins/com.bpmnstudio.runtime.activitifamily) |
| Bundle | `com.bpmnstudio.runtime.activitifamily` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | Shared implementation for the Activiti and Flowable profiles: property sections, validators, quick fixes, built-in task types and class references. Each runtime passes its own dialect, so this bundle has no engine branches. `FamilyExpressions` lists the variables an expression can read per element. |
| API | Internal to the Activiti and Flowable runtimes. Exported package `com.bpmnstudio.runtime.activitifamily`. |
| Requires | `org.eclipse.core.runtime` 3.29.0, `com.bpmnstudio.core` 1.1.0, `com.bpmnstudio.runtime.api` 1.1.0 |
| Shipped in | Features `com.bpmnstudio.feature.activiti` and `com.bpmnstudio.feature.flowable` |
| Extension points | None. It is a library used by the two runtime bundles. |

Key classes:

- [`ActivitiDialect`](../../plugins/com.bpmnstudio.runtime.activitifamily/src/com/bpmnstudio/runtime/activitifamily/ActivitiDialect.java): record with the engine name, preferred prefix and namespace. Constants `ACTIVITI` and `FLOWABLE`.
- [`ActivitiFamilyRuntime`](../../plugins/com.bpmnstudio.runtime.activitifamily/src/com/bpmnstudio/runtime/activitifamily/ActivitiFamilyRuntime.java): static entry points (`propertySections`, `classReferences`, `customTasks`) taking a dialect.
- `ActivitiFamilySections`, `ActivitiFamilyValidators` (`<prefix>.*` rules), `FamilyClassReferences`, `FamilyXml`.
- Quick fixes: `NamespaceConversionFix` (converts between `activiti:` and `flowable:` extensions) and `WrapConditionFix`.

Tests: `ActivitiFamilyWiringTest` in `tests/com.bpmnstudio.tests`. The engine parsers are checked in `tests/com.bpmnstudio.engine.compat`.

---

## com.bpmnstudio.runtime.activiti

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.runtime.activiti`](../../plugins/com.bpmnstudio.runtime.activiti) |
| Bundle | `com.bpmnstudio.runtime.activiti` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | The Activiti runtime profile, registered as "Activiti 5.x - 9.x". |
| API | Internal. The class is registered through the SPI. |
| Requires | `org.eclipse.core.runtime`, `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.runtime.activitifamily` (all 1.1.0) |
| Shipped in | Feature `com.bpmnstudio.feature.activiti` |
| Extension points | **Implemented:** `com.bpmnstudio.runtime.api.targetRuntime`, runtime id `com.bpmnstudio.runtime.activiti`, class [`ActivitiTargetRuntime`](../../plugins/com.bpmnstudio.runtime.activiti/src/com/bpmnstudio/runtime/activiti/ActivitiTargetRuntime.java) ([`plugin.xml`](../../plugins/com.bpmnstudio.runtime.activiti/plugin.xml)). |

`ActivitiTargetRuntime` declares the namespace `http://activiti.org/bpmn` under the prefix `activiti`, detects it from the namespace or the exporter, and delegates property sections, class references, custom tasks, validators and quick fixes to `ActivitiFamilyRuntime` with `ActivitiDialect.ACTIVITI`.

Tests: `ActivitiFamilyWiringTest` and `tests/com.bpmnstudio.engine.compat`.

---

## com.bpmnstudio.runtime.flowable

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.runtime.flowable`](../../plugins/com.bpmnstudio.runtime.flowable) |
| Bundle | `com.bpmnstudio.runtime.flowable` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | The Flowable runtime profile, registered as "Flowable 6.x - 8.x". |
| API | Internal. The class is registered through the SPI. |
| Requires | `org.eclipse.core.runtime`, `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.runtime.activitifamily` (all 1.1.0) |
| Shipped in | Feature `com.bpmnstudio.feature.flowable` |
| Extension points | **Implemented:** `com.bpmnstudio.runtime.api.targetRuntime`, runtime id `com.bpmnstudio.runtime.flowable`, class [`FlowableTargetRuntime`](../../plugins/com.bpmnstudio.runtime.flowable/src/com/bpmnstudio/runtime/flowable/FlowableTargetRuntime.java) ([`plugin.xml`](../../plugins/com.bpmnstudio.runtime.flowable/plugin.xml)). |

`FlowableTargetRuntime` declares `http://flowable.org/bpmn` (prefix `flowable`) and delegates to `ActivitiFamilyRuntime` with `ActivitiDialect.FLOWABLE`.

Tests: `ActivitiFamilyWiringTest` and `tests/com.bpmnstudio.engine.compat`.

---

## com.bpmnstudio.runtime.jbpm

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.runtime.jbpm`](../../plugins/com.bpmnstudio.runtime.jbpm) |
| Bundle | `com.bpmnstudio.runtime.jbpm` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | The jBPM 7.74.1.Final runtime profile: `drools` and `bpsim` vendor namespaces, runtime detection, jBPM property descriptors, the `.wid` work item parser and jBPM validation. |
| API | Internal. The class is registered through the SPI. |
| Requires | `org.eclipse.core.runtime`, `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api` (all 1.1.0). The jBPM engine JARs are not required by the bundle. |
| Shipped in | Feature `com.bpmnstudio.feature.jbpm` |
| Extension points | **Implemented:** `com.bpmnstudio.runtime.api.targetRuntime`, runtime id `com.bpmnstudio.runtime.jbpm.7`, class [`JbpmTargetRuntime`](../../plugins/com.bpmnstudio.runtime.jbpm/src/com/bpmnstudio/runtime/jbpm/JbpmTargetRuntime.java) ([`plugin.xml`](../../plugins/com.bpmnstudio.runtime.jbpm/plugin.xml)). |

Key classes:

- [`JbpmTargetRuntime`](../../plugins/com.bpmnstudio.runtime.jbpm/src/com/bpmnstudio/runtime/jbpm/JbpmTargetRuntime.java): namespaces `http://www.jboss.org/drools` (`drools`) and `http://www.bpsim.org/schemas/1.0` (`bpsim`), detection with confidence values, property descriptors, `onProjectResource` and `forgetProjectResource` for `.wid` files.
- [`WidParser`](../../plugins/com.bpmnstudio.runtime.jbpm/src/com/bpmnstudio/runtime/jbpm/WidParser.java): a data-only parser for jBPM `.wid` work item definitions. It never evaluates MVEL, Groovy or Java.
- [`JbpmValidator`](../../plugins/com.bpmnstudio.runtime.jbpm/src/com/bpmnstudio/runtime/jbpm/JbpmValidator.java): jBPM rules, run by `RuntimeRegistry.validateAll`.

Tests: `WidResourceLifecycleTest`, `WidResourceScopeTest` and `RuntimeFrameworkAndProfilesTest` in `tests/com.bpmnstudio.tests`. Engine execution tests are in `tests/com.bpmnstudio.jbpm.integration`.

---

## com.bpmnstudio.renderer

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.renderer`](../../plugins/com.bpmnstudio.renderer) |
| Bundle | `com.bpmnstudio.renderer` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | Hosts the offline bpmn-js canvas in an SWT `Browser` and implements the Java-to-JavaScript and JavaScript-to-Java bridge. |
| API | Internal to `com.bpmnstudio.ui`. Exported package `com.bpmnstudio.renderer`. |
| Requires | `org.eclipse.core.runtime` 3.29.0, `org.eclipse.swt` 3.124.0, `org.eclipse.jface` 3.32.0, `com.bpmnstudio.core` 1.1.0 |
| Shipped in | Feature `com.bpmnstudio.feature.core` |
| Extension points | None. |

Key classes:

- [`SwtBpmnJsRenderer`](../../plugins/com.bpmnstudio.renderer/src/com/bpmnstudio/renderer/SwtBpmnJsRenderer.java): creates the `Browser`, the `bpmnStudioBridge` `BrowserFunction`, and the `browser.execute` calls to `window.BpmnStudioHost`.
- [`IBpmnRenderer`](../../plugins/com.bpmnstudio.renderer/src/com/bpmnstudio/renderer/IBpmnRenderer.java): the renderer-agnostic interface the editor uses ([ADR-001](../ADR-001-renderer-decision.md)).
- [`OfflineAssetManager`](../../plugins/com.bpmnstudio.renderer/src/com/bpmnstudio/renderer/OfflineAssetManager.java): extracts the three required assets to a temporary directory and verifies them.
- [`RendererSecurityPolicy`](../../plugins/com.bpmnstudio.renderer/src/com/bpmnstudio/renderer/RendererSecurityPolicy.java): the navigation allow list.

### frontend/

[`plugins/com.bpmnstudio.renderer/frontend`](../../plugins/com.bpmnstudio.renderer/frontend) is the Node project that builds the canvas.

- `package.json` pins `bpmn-js` 17.11.1, `diagram-js-grid` 1.1.0 and `esbuild` 0.24.2 (`npm run build` runs `node build.mjs`). The lock file is `package-lock.json`.
- [`src/index.js`](../../plugins/com.bpmnstudio.renderer/frontend/src/index.js) defines `window.BpmnStudioHost` and `notifyHost`. [`src/styles.css`](../../plugins/com.bpmnstudio.renderer/frontend/src/styles.css) holds the canvas styles.
- [`build.mjs`](../../plugins/com.bpmnstudio.renderer/frontend/build.mjs) bundles the JavaScript and CSS into `web/dist/` (`bpmn-studio-canvas.js`, `bpmn-studio-canvas.css`) and writes `web/dist/index.html` with the Content Security Policy.
- `web/dist/` is generated and listed in `.gitignore`. `build.properties` packages it (`bin.includes` lists `web/dist/`). Run the frontend build before Maven. See [building.md](building.md).

Tests: `RendererOfflineAndPerformanceTest` in `tests/com.bpmnstudio.tests`.

---

## com.bpmnstudio.ui

| | |
|---|---|
| Path | [`plugins/com.bpmnstudio.ui`](../../plugins/com.bpmnstudio.ui) |
| Bundle | `com.bpmnstudio.ui` 1.1.0.qualifier, singleton, lazy activation, activator `com.bpmnstudio.ui.BpmnUiActivator` |
| Packaging | `eclipse-plugin` |
| Purpose | The Eclipse integration: the multi-page BPMN editor, the properties panel, the outline, problem markers and quick fixes, batch validation, preferences, project runtime property page, the new diagram wizard and the validate command, the field help popup (`FieldHelp`), the expression editor (`ExpressionEditorDialog`), expression highlighting, snippets and Ctrl+Space proposals. |
| API | Internal. Exported packages `com.bpmnstudio.ui`, `.editor`, `.handlers`, `.markers`, `.preferences`, `.wizard`. The package `com.bpmnstudio.ui.java` is not exported. |
| Requires | `org.eclipse.core.runtime`, `org.eclipse.core.resources`, `org.eclipse.ui`, `org.eclipse.ui.ide`, `org.eclipse.ui.views`, `org.eclipse.jface`, `org.eclipse.swt`, `org.eclipse.ui.forms`, `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.renderer` (all 1.1.0). Optional: `org.eclipse.jdt.core`, `org.eclipse.jdt.ui`. |
| Shipped in | Feature `com.bpmnstudio.feature.core` |

Extension points used (all in [`plugin.xml`](../../plugins/com.bpmnstudio.ui/plugin.xml)):

| Point | Contribution |
|---|---|
| `org.eclipse.core.contenttype.contentTypes` | Content type `com.bpmnstudio.contentType.bpmn` |
| `org.eclipse.ui.editors` | `BpmnStudioEditor` |
| `org.eclipse.ui.newWizards` | Category `com.bpmnstudio.ui.wizardCategory` and `NewBpmnDiagramWizard` |
| `org.eclipse.ui.preferencePages` | `BpmnStudioPreferencePage` |
| `org.eclipse.ui.propertyPages` | `BpmnProjectPropertyPage` (project runtime selection) |
| `org.eclipse.core.resources.markers` | `problemMarker` |
| `org.eclipse.ui.ide.markerResolution` | `BpmnMarkerResolutionGenerator` |
| `org.eclipse.ui.commands`, `org.eclipse.ui.handlers`, `org.eclipse.ui.menus` | Command `com.bpmnstudio.ui.commands.validateBpmn` ("Validate BPMN 2.0 Diagrams") handled by `ValidateBpmnHandler`, shown in the popup menu when resources are selected |

Key classes:

- [`BpmnStudioEditor`](../../plugins/com.bpmnstudio.ui/src/com/bpmnstudio/ui/editor/BpmnStudioEditor.java): owns the `BpmnDocument` and the `CommandStack`, drives the renderer, and handles the Diagram and XML Source pages and resource changes.
- `PropertiesPanel`, `RowEditDialog`, `ClassTypeActions`, `ValidationSummary`, `BpmnOutlinePage`.
- `markers/`: `BpmnMarkerManager` (publishes `problemMarker` markers), `BpmnBatchValidationJob` (workspace validation), `BpmnMarkerResolutionGenerator` (quick fixes).
- `java/`: JDT-based class checks (`JavaReferenceValidator`, `JdtTypeSupport`), loaded only when JDT is present.
- `wizard/NewBpmnDiagramWizard`, `preferences/`, `BpmnImages`.

Tests: the UI bundle has no test sources, and `tests/com.bpmnstudio.tests` does not load it. The command layer and validation are tested in the core and runtime tests. Visual checks follow [releng/qa](#relengqa) and [UX-GUIDELINES.md](../UX-GUIDELINES.md).

---

## com.bpmnstudio.runtime.sample

| | |
|---|---|
| Path | [`examples/com.bpmnstudio.runtime.sample`](../../examples/com.bpmnstudio.runtime.sample) |
| Bundle | `com.bpmnstudio.runtime.sample` 1.1.0.qualifier, singleton, `JavaSE-21` |
| Packaging | `eclipse-plugin` |
| Purpose | "Acme Sample Engine 1.0 (SDK Example)": a third-party runtime that shows the SPI without any change to the core bundles. |
| API | Example code. Exported package `com.bpmnstudio.runtime.sample`. |
| Requires | `org.eclipse.core.runtime`, `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api` (all 1.1.0) |
| Shipped in | Feature `com.bpmnstudio.feature.sdk` |
| Extension points | **Implemented:** `com.bpmnstudio.runtime.api.targetRuntime`, runtime id `com.bpmnstudio.runtime.sample.acme`, class [`AcmeSampleRuntime`](../../examples/com.bpmnstudio.runtime.sample/src/com/bpmnstudio/runtime/sample/AcmeSampleRuntime.java) ([`plugin.xml`](../../examples/com.bpmnstudio.runtime.sample/plugin.xml)). |

`AcmeSampleRuntime` uses the namespace `http://example.org/acme/bpmn/1.0` and demonstrates detection, vendor namespaces, a property section for service tasks, a table field for `acme:param` elements, property descriptors, a custom task, a palette entry and a validator (rule `acme.audit.missingLevel`). The [extending guide](extending.md) walks through it.

Tests: `thirdPartyAcmeSampleRuntimeValidatesWithoutCoreChanges` in `RuntimeFrameworkAndProfilesTest` (`tests/com.bpmnstudio.tests`).

---

## examples/diagrams

| | |
|---|---|
| Path | [`examples/diagrams`](../../examples/diagrams) |
| Packaging | Not a bundle. It has no build file and is not part of any feature. |
| Purpose | Sample `.bpmn` and `.bpmn2` files for manual testing, for the QA workspace and for the CLI smoke run. |

| File | Use |
|---|---|
| [`order-approval.bpmn`](../../examples/diagrams/order-approval.bpmn) | Validated by the CLI smoke step in `build.yml` |
| [`jbpm-order-approval.bpmn2`](../../examples/diagrams/jbpm-order-approval.bpmn2) | jBPM sample. Validated by the CLI smoke step in `build.yml` |
| [`flowable-loan-review.bpmn`](../../examples/diagrams/flowable-loan-review.bpmn) | Flowable sample |
| [`partial-layout.bpmn2`](../../examples/diagrams/partial-layout.bpmn2) | Manual testing (the name suggests incomplete diagram interchange data) |
| [`validation-errors.bpmn`](../../examples/diagrams/validation-errors.bpmn) | Manual testing (the name suggests deliberate validation problems) |

No test reads `partial-layout.bpmn2` or `validation-errors.bpmn`. The jBPM integration test builds its own XML inline. See [releng/qa/README.md](../../releng/qa/README.md) for the QA workspace setup.

---

## Features

Each feature is an `eclipse-feature` in `features/`. Every feature's `build.properties` lists only `feature.xml` in `bin.includes`. Every feature declares the Apache-2.0 license. Runtime features require `com.bpmnstudio.feature.core` at version 1.1.0 or later.

| Feature | Folder | Label | Plug-ins | Category ([`category.xml`](../../repository/category.xml)) |
|---|---|---|---|---|
| `com.bpmnstudio.feature.core` | [features/com.bpmnstudio.feature.core](../../features/com.bpmnstudio.feature.core) | BPMN Studio - Core Modeler | `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.renderer`, `com.bpmnstudio.ui` | `bpmnstudio.core` |
| `com.bpmnstudio.feature.jbpm` | [features/com.bpmnstudio.feature.jbpm](../../features/com.bpmnstudio.feature.jbpm) | BPMN Studio - jBPM Runtime Extension (7.74.1.Final) | `com.bpmnstudio.runtime.jbpm` | `bpmnstudio.runtimes` |
| `com.bpmnstudio.feature.flowable` | [features/com.bpmnstudio.feature.flowable](../../features/com.bpmnstudio.feature.flowable) | BPMN Studio - Flowable Runtime Extension | `com.bpmnstudio.runtime.activitifamily`, `com.bpmnstudio.runtime.flowable` | `bpmnstudio.runtimes` |
| `com.bpmnstudio.feature.activiti` | [features/com.bpmnstudio.feature.activiti](../../features/com.bpmnstudio.feature.activiti) | BPMN Studio - Activiti Runtime Extension | `com.bpmnstudio.runtime.activitifamily`, `com.bpmnstudio.runtime.activiti` | `bpmnstudio.runtimes` |
| `com.bpmnstudio.feature.sdk` | [features/com.bpmnstudio.feature.sdk](../../features/com.bpmnstudio.feature.sdk) | BPMN Studio - Runtime Extension SDK & Sample Runtime | `com.bpmnstudio.runtime.sample` | `bpmnstudio.sdk` |

---

## repository

| | |
|---|---|
| Path | [`repository`](../../repository) |
| Packaging | `eclipse-repository` (artifact `com.bpmnstudio.repository`) |
| Purpose | Builds the p2 update site, the offline archive with its SHA-256 checksum, and the CycloneDX SBOM. |
| Inputs | [`category.xml`](../../repository/category.xml) groups the five features into the categories above. |
| Outputs | `repository/target/repository/` (the p2 site), `repository/target/com.bpmnstudio.repository-<version>.zip`, its `.zip.sha256`, and `repository/target/bpmn-studio-sbom.json` and `bpmn-studio-sbom.xml`. |
| Signing | The `sign` profile in [`pom.xml`](../../repository/pom.xml) runs `tycho-gpg-plugin` with the Bouncy Castle signer when `-Psign` and `-Dtycho.pgp.signer.bc.secretKeys=<file>` are given. The file path is the only input; the key is never part of the repository. |

The release workflow publishes these outputs. See [releasing.md](releasing.md).

---

## releng/target-platform

| | |
|---|---|
| Path | [`releng/target-platform`](../../releng/target-platform) |
| Packaging | `eclipse-target-definition` |
| Target file | [`com.bpmnstudio.target.target`](../../releng/target-platform/com.bpmnstudio.target.target) |
| Purpose | Defines the Eclipse platform the bundles compile against. |
| Content | Repository `https://download.eclipse.org/releases/2025-03`, with the unit `org.eclipse.sdk.feature.group`. Source is included. |

The baseline and the compatibility policy are in [ADR-002](../ADR-002-compatibility-baseline.md). That ADR refers to the file as `releng/target-platform/bpmn-studio.target`. The file in the repository is `com.bpmnstudio.target.target`.

---

## tools/bpmn-studio-cli

| | |
|---|---|
| Path | [`tools/bpmn-studio-cli`](../../tools/bpmn-studio-cli) |
| Artifact | `bpmn-studio-cli`, packaging `jar`, Java 21. Built outside the Tycho reactor with plain Maven. |
| Purpose | Headless validator for CI. It validates `.bpmn` and `.bpmn2` files with the same XSD, core and runtime rules as the editor. |
| Depends on | The `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.runtime.jbpm`, `com.bpmnstudio.runtime.flowable`, `com.bpmnstudio.runtime.activitifamily` and `com.bpmnstudio.runtime.activiti` artifacts at `${bpmnstudio.version}`, plus Equinox and JUnit. |
| Output | `target/bpmn-studio-cli-<version>.jar` (maven-shade-plugin). |

Key classes in `src/main/java/com/bpmnstudio/cli/`:

- [`BpmnStudioCli`](../../tools/bpmn-studio-cli/src/main/java/com/bpmnstudio/cli/BpmnStudioCli.java): entry point and exit codes.
- `CliOptions`: options `--runtime`, `--fail-on`, `--format`, `--output`, `--list-runtimes`, `--help`.
- `RuntimeSelector`: maps a `--runtime` value to one runtime (generic keyword, exact id, or a short name that identifies exactly one runtime).
- `FileCollector`, `FileValidator`, `ValidationReport`, `ReportWriter` (text, JSON and JUnit XML).
- `RuntimeCatalog` and `PluginXmlScanner`: discover runtimes from `plugin.xml` files, so the CLI never names engine classes.

The `maven-dependency-plugin` copies each runtime's `plugin.xml` to `target/classes/bpmnstudio-plugins/<artifactId>/`. The CLI reads those files at run time.

Tests: `BpmnStudioCliTest` (unit tests) and `BpmnStudioCliIT`, which runs the shaded jar in a child JVM through failsafe. See [building.md](building.md).

---

## tests/com.bpmnstudio.tests

| | |
|---|---|
| Path | [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests) |
| Packaging | `eclipse-test-plugin`, run by `tycho-surefire` with `useUIHarness=false` |
| Purpose | All OSGi unit, integration, security and performance tests. `FieldReferenceDocTest` generates the field reference pages in `docs/user-guide/fields/` from the help text and fails when they are out of date (`-Dbpmnstudio.updateFieldDocs=true` regenerates them). |
| Requires | `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.renderer`, `com.bpmnstudio.runtime.jbpm`, `com.bpmnstudio.runtime.flowable`, `com.bpmnstudio.runtime.activitifamily`, `com.bpmnstudio.runtime.activiti`, `com.bpmnstudio.runtime.sample` (all 1.1.0). The surefire configuration adds the jBPM, Flowable, Activiti and sample bundles to the test runtime. |

Test classes in `src/com/bpmnstudio/tests/`: `XmlSecurityAndPreservationTest`, `MinimalDiffSaveTest`, `SnapshotCommandTest`, `PropertyEditingTest`, `ActivitiFamilyWiringTest`, `TimerExpressionsTest`, `ConditionRulesTest`, `GatewayBranchesTest`, `CommandAndValidationTest`, `ValidationScalingTest`, `RendererOfflineAndPerformanceTest`, `RuntimeFrameworkAndProfilesTest` and `WidResourceLifecycleTest`.

The `qa/` sub-package holds the regression suites `QaBpmnElementAndValidationTest`, `QaPerformanceBenchmarkTest`, `QaRoundTripAndIntegrityTest`, `QaRuntimeSpiAndJbpmTest` and `QaSecurityHardeningTest`.

---

## tests/com.bpmnstudio.jbpm.integration

| | |
|---|---|
| Path | [`tests/com.bpmnstudio.jbpm.integration`](../../tests/com.bpmnstudio.jbpm.integration) |
| Packaging | `jar`, plain Maven. It is outside the Tycho reactor. |
| Purpose | Runs saved BPMN files on the real jBPM 7.74.1.Final engine (`jbpm-bpmn2`). |
| Depends on | `com.bpmnstudio.core` 1.1.0-SNAPSHOT from the local Maven repository, so the reactor build must run `install` first. |

Test classes: [`JbpmEngineRoundTripExecutionTest`](../../tests/com.bpmnstudio.jbpm.integration/src/test/java/com/bpmnstudio/jbpm/integration/JbpmEngineRoundTripExecutionTest.java) and `QaJbpmEndToEndWorkflowTest`. The jBPM parser logs `ExtensibleXmlParser ... cvc-elt` errors from its lenient schema check. These errors are expected and do not fail the build.

---

## tests/com.bpmnstudio.engine.compat

| | |
|---|---|
| Path | [`tests/com.bpmnstudio.engine.compat`](../../tests/com.bpmnstudio.engine.compat) |
| Packaging | `jar`, plain Maven. It is outside the Tycho reactor. |
| Purpose | Edits diagrams through the property sections, saves them, and parses the result with each engine's own `BpmnXMLConverter`. This shows that the output is readable by the engines. |
| Depends on | `com.bpmnstudio.core`, `com.bpmnstudio.runtime.api`, `com.bpmnstudio.runtime.activitifamily`, `com.bpmnstudio.runtime.activiti` and `com.bpmnstudio.runtime.flowable` at 1.1.0-SNAPSHOT, plus the engine artifacts. |
| Properties | `activiti.version` (default `9.0.0`) and `flowable.version` (default `8.0.0`). |

Test classes: `ActivitiConverterCompatTest`, `FlowableConverterCompatTest`, `ActivitiTruncationProbeTest`, with the helpers `EditedBpmn` and `Versions`. The baseline is in [ADR-002](../ADR-002-compatibility-baseline.md), and the findings are in [ENGINE-EXTENSIONS.md](../ENGINE-EXTENSIONS.md). Activiti 9.0.0 is compiled for Java 25. See [building.md](building.md).

---

## releng/qa

| | |
|---|---|
| Path | [`releng/qa`](../../releng/qa) |
| Purpose | Visual QA of the running editor on Windows: install the local p2 build into a separate Eclipse, then take screenshots and send clicks and keys. |
| Contents | `eclipse-qa.ps1` and [`README.md`](../../releng/qa/README.md). |

It is not a Maven module. Its procedure is in [releng/qa/README.md](../../releng/qa/README.md), and [UX-GUIDELINES.md](../UX-GUIDELINES.md) says when it is required.
