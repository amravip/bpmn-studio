# com.bpmnstudio.engine.compat

Compatibility tests that save diagrams through the Activiti and Flowable property sections and then parse the result with each engine's own `BpmnXMLConverter`. This shows that the saved XML is readable by the engine versions that BPMN Studio claims to support. It is a plain Maven module outside the Tycho reactor.

## Key entry points

- `ActivitiConverterCompatTest` and `FlowableConverterCompatTest`: the compatibility checks.
- `ActivitiTruncationProbeTest`: the probe for the Activiti 9.0 multi-instance parser issue.
- `Versions`: the engine versions under test. The properties `activiti.version` (default `9.0.0`) and `flowable.version` (default `8.0.0`) select them.

## Build and test

Run the reactor build with `install` first. Then run each pair of versions:

```bash
./mvnw -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=5.22.0 -Dflowable.version=6.0.0
./mvnw -f tests/com.bpmnstudio.engine.compat/pom.xml test -Dactiviti.version=6.0.0 -Dflowable.version=6.0.0
```

Activiti 9.0.0 is compiled for Java 25, so run the default pair with a JDK 25 `JAVA_HOME`. See [building.md](../../docs/developer/building.md).

## Reference

See [components.md](../../docs/developer/components.md#testscombpmnstudioenginecompat). The findings of these tests are in [ENGINE-EXTENSIONS.md](../../docs/ENGINE-EXTENSIONS.md#verified-with-the-engines-own-parsers).
