# com.bpmnstudio.tests

The OSGi test bundle for BPMN Studio. It holds the unit, integration, security and performance tests for the core, the renderer and the runtime bundles. It runs inside the Tycho build with `tycho-surefire`, headless.

## Key entry points

- Test classes in [`src/com/bpmnstudio/tests/`](src/com/bpmnstudio/tests/), for example `XmlSecurityAndPreservationTest`, `MinimalDiffSaveTest`, `RuntimeFrameworkAndProfilesTest` and `ActivitiFamilyWiringTest`.
- The `qa/` sub-package ([`src/com/bpmnstudio/tests/qa/`](src/com/bpmnstudio/tests/qa/)): regression suites, including `QaSecurityHardeningTest` and `QaRoundTripAndIntegrityTest`.
- [`build.properties`](build.properties) and [`META-INF/MANIFEST.MF`](META-INF/MANIFEST.MF): the bundle requirements, which include every runtime bundle.

## Build and test

Run the full build, which includes these tests:

```bash
./mvnw clean install
```

Run one test class:

```bash
./mvnw verify -Dtest=XmlSecurityAndPreservationTest -Dsurefire.failIfNoSpecifiedTests=false
```

See [building.md](../../docs/developer/building.md) for the other commands.

## Reference

See [components.md](../../docs/developer/components.md#testscombpmnstudiotests).
