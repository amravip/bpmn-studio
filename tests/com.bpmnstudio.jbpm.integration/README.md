# com.bpmnstudio.jbpm.integration

Tests that run saved BPMN Studio diagrams on the real jBPM 7.74.1.Final engine. This is a plain Maven module outside the Tycho reactor, so it uses the `com.bpmnstudio.core` artifact from the local Maven repository.

## Key entry points

- [`JbpmEngineRoundTripExecutionTest`](src/test/java/com/bpmnstudio/jbpm/integration/JbpmEngineRoundTripExecutionTest.java): edits a diagram, saves it, and runs it on the engine.
- `QaJbpmEndToEndWorkflowTest`: an end-to-end workflow test.

## Build and test

Run the reactor build with `install` first, so that `com.bpmnstudio.core` 1.1.0-SNAPSHOT is in the local repository:

```bash
./mvnw clean install
./mvnw -f tests/com.bpmnstudio.jbpm.integration/pom.xml test
```

Run one class:

```bash
./mvnw -f tests/com.bpmnstudio.jbpm.integration/pom.xml test -Dtest=JbpmEngineRoundTripExecutionTest
```

The `cvc-elt` ERROR lines in the output come from the jBPM XSD check and are expected.

## Reference

See [components.md](../../docs/developer/components.md#testscombpmnstudiojbpmintegration) and [building.md](../../docs/developer/building.md).
