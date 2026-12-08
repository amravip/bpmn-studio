# BPMN 2.0.2 Element Conformance Matrix

**Standard:** OMG BPMN 2.0.2 (Process Modeling Conformance target)  
**Note:** BPMN Studio does not claim BPMN Complete Conformance, Execution Conformance, or Choreography Conformance.

Legend: `Y` = Implemented & Tested | `P` = Preserved in XML (no loss on round-trip) | `R` = Rendered & Editable in `bpmn-js` | `Planned` = Scheduled for later P1/P2 milestone

| Category | Element / Construct | Priority | Render (`bpmn-js`) | Create / Edit | XML Round-Trip | Semantic Validation |
|---|---|---|---|---|---|---|
| **Activities** | Generic Task (`task`) | P0 | Y | Y | Y | Y |
| | User Task (`userTask`) | P0 | Y | Y | Y | Y |
| | Service Task (`serviceTask`) | P0 | Y | Y | Y | Y |
| | Script Task (`scriptTask`) | P0 | Y | Y | Y | Y |
| | Manual Task (`manualTask`) | P0 | Y | Y | Y | Y |
| | Business Rule Task (`businessRuleTask`) | P0 | Y | Y | Y | Y |
| | Send Task (`sendTask`) | P0 | Y | Y | Y | Y |
| | Receive Task (`receiveTask`) | P0 | Y | Y | Y | Y |
| | Call Activity (`callActivity`) | P0 | Y | Y | Y | Y |
| | Embedded Subprocess (`subProcess`) | P0 | Y | Y | Y | Y |
| **Advanced Activities** | Event Subprocess (`triggeredByEvent="true"`) | P1 | Y | Y | Y | Y |
| | Transaction (`transaction`) | P1 | Y | Y | Y | P |
| | Ad-Hoc Subprocess (`adHocSubProcess`) | P1 | Y | Y | Y | P |
| | Standard Loop (`standardLoopCharacteristics`) | P1 | Y | Y | Y | P |
| | Multi-Instance (`multiInstanceLoopCharacteristics`) | P1 | Y | Y | Y | Y |
| | Compensation (`isForCompensation`) | P1 | Y | Y | Y | P |
| **Events** | Start Event (`startEvent`) | P0 | Y | Y | Y | Y |
| | Intermediate Catch Event (`intermediateCatchEvent`) | P0 | Y | Y | Y | Y |
| | Intermediate Throw Event (`intermediateThrowEvent`) | P0 | Y | Y | Y | Y |
| | End Event (`endEvent`) | P0 | Y | Y | Y | Y |
| | Boundary Event (`boundaryEvent`) | P0 | Y | Y | Y | Y |
| | Timer, Message, Signal, Error, Terminate Definitions | P0 | Y | Y | Y | Y |
| | Conditional, Escalation, Link, Cancel, Compensation, Multiple | P1 | Y | Y | Y | P |
| **Gateways** | Exclusive Gateway (`exclusiveGateway`) | P0 | Y | Y | Y | Y |
| | Parallel Gateway (`parallelGateway`) | P0 | Y | Y | Y | Y |
| | Inclusive Gateway (`inclusiveGateway`) | P0 | Y | Y | Y | Y |
| | Event-Based Gateway (`eventBasedGateway`) | P0 | Y | Y | Y | Y |
| | Complex Gateway (`complexGateway`) | P1 | Y | Y | Y | P |
| **Connections** | Sequence Flow (`sequenceFlow`), Conditional & Default | P0 | Y | Y | Y | Y |
| | Message Flow (`messageFlow`) | P0 | Y | Y | Y | Y |
| | Association (`association`) | P1 | Y | Y | Y | Y |
| | Data Input/Output Association | P1 | Y | Y | Y | P |
| **Collaboration** | Collaboration, Participant / Pool, LaneSet, Lane | P0/P1 | Y | Y | Y | Y |
| **Data & Artifacts** | Data Object, Data Object Reference, Data Store, Group, Text Annotation | P1 | Y | Y | Y | P |
| **Root Definitions** | `definitions`, `import`, `itemDefinition`, `message`, `signal`, `error`, `escalation`, `interface`, `operation`, `resource`, `property`, `documentation` | P0/P1 | N/A | Y (Props/XML) | Y | Y |
| **Choreography & Conversation** | `choreography`, `conversation` | P2 | Planned | Planned | **Y (Preserved)** | P |
