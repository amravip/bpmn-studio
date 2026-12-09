# releng/target-platform

The Tycho target definition. It defines the Eclipse platform that every bundle in the repository compiles and runs against.

## Key entry points

- [`com.bpmnstudio.target.target`](com.bpmnstudio.target.target): the target definition. It points at the Eclipse 2025-03 release repository, `https://download.eclipse.org/releases/2025-03`, and includes the unit `org.eclipse.sdk.feature.group`.
- [`pom.xml`](pom.xml): the `eclipse-target-definition` module that the root reactor builds first.

## Use

Tycho reads the target during the build, so you need network access the first time. To develop in Eclipse PDE, set this file as the active target platform. The steps are in [building.md](../../docs/developer/building.md#running-the-editor-from-eclipse-pde).

## Reference

The compatibility policy and the baseline are in [ADR-002](../../docs/ADR-002-compatibility-baseline.md). See [components.md](../../docs/developer/components.md#relengtarget-platform).
