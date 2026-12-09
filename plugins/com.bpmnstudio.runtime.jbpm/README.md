# com.bpmnstudio.runtime.jbpm

The jBPM 7.74.1.Final runtime profile. It declares the `drools` and `bpsim` namespaces, detects jBPM files, provides jBPM property descriptors, parses `.wid` work item definitions as data, and runs jBPM validation. The bundle does not load the jBPM engine.

## Key entry points

- `JbpmTargetRuntime` ([`src/com/bpmnstudio/runtime/jbpm/JbpmTargetRuntime.java`](src/com/bpmnstudio/runtime/jbpm/JbpmTargetRuntime.java)): the `ITargetRuntime` implementation, including `onProjectResource` for `.wid` files.
- `WidParser` ([`src/com/bpmnstudio/runtime/jbpm/WidParser.java`](src/com/bpmnstudio/runtime/jbpm/WidParser.java)): a data-only parser. It never evaluates MVEL, Groovy or Java.
- `JbpmValidator` ([`src/com/bpmnstudio/runtime/jbpm/JbpmValidator.java`](src/com/bpmnstudio/runtime/jbpm/JbpmValidator.java)): the jBPM rules.
- [`plugin.xml`](plugin.xml): the `targetRuntime` registration with id `com.bpmnstudio.runtime.jbpm.7`.

## Build and test

Build the reactor as described in [building.md](../../docs/developer/building.md). Tests are `WidResourceLifecycleTest` and `RuntimeFrameworkAndProfilesTest` in [`tests/com.bpmnstudio.tests`](../../tests/com.bpmnstudio.tests). Execution tests on the real jBPM engine are in [`tests/com.bpmnstudio.jbpm.integration`](../../tests/com.bpmnstudio.jbpm.integration), run with `./mvnw -f tests/com.bpmnstudio.jbpm.integration/pom.xml test`.

## Reference

See [components.md](../../docs/developer/components.md#combpmnstudioruntimejbpm).
