# examples/diagrams

Sample BPMN files for manual testing, for the QA workspace, and for the CLI smoke run in CI. This folder is not a bundle: it has no build file and is not included in any feature.

## Files

| File | Runtime namespace declared | Used by |
|---|---|---|
| `order-approval.bpmn` | None of the built-in runtimes (it declares `acme`, `http://example.com/schema/acme-workflow`) | CI smoke run of the CLI (`build.yml`) |
| `jbpm-order-approval.bpmn2` | jBPM (`drools`) | CI smoke run of the CLI (`build.yml`) |
| `flowable-loan-review.bpmn` | Flowable (`flowable`) | Manual testing |
| `partial-layout.bpmn2` | jBPM (`drools`) | Manual testing |
| `validation-errors.bpmn` | None | Manual testing |

No test reads `partial-layout.bpmn2` or `validation-errors.bpmn`.

## Try a file

Validate a file from the command line:

```bash
java -jar tools/bpmn-studio-cli/target/bpmn-studio-cli-1.1.0-SNAPSHOT.jar validate examples/diagrams/order-approval.bpmn
```

The jar is built as described in [building.md](../../docs/developer/building.md).

## Reference

See [components.md](../../docs/developer/components.md#examplesdiagrams).
