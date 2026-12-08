# AGENTS.md — Engineering Guidelines for BPMN Studio for Eclipse

## Architecture Rules
1. **Single Authoritative Semantic Model**: `com.bpmnstudio.core` owns the DOM-backed BPMN 2.0 XML document (`BpmnDocument`), undoable command stack (`CommandStack`), preservation engine, and validation service. Never bypass commands for user edits.
2. **Engine Independence**: Core bundles (`com.bpmnstudio.core`, `com.bpmnstudio.renderer`, `com.bpmnstudio.ui`, `com.bpmnstudio.runtime.api`) MUST NOT contain engine-specific branches (`jbpm`, `flowable`, `activiti`, `camunda`). Engine behavior belongs exclusively in runtime extension bundles implementing `com.bpmnstudio.runtime.api`.
3. **Zero-Loss XML Preservation**:
   - Opening and saving a document with no semantic/diagram changes MUST preserve the exact original bytes.
   - Editing an element MUST preserve unknown vendor namespaces, extension elements, QName namespace bindings, CDATA sections, comments, and unrelated BPMNDI shapes/edges.
4. **Security Hardening (NFR-08)**:
   - Always disable DTDs, external general/parameter entities, and external schema fetching in XML parsers (`XmlSecurity`).
   - Enforce bounded XML size and nesting depth.
   - Never execute scripts, expressions, `.wid` handlers, or user classes while modeling or scanning workspace resources.
   - Restrict embedded browser navigation to trusted local assets only and sanitize exported SVG/labels.
5. **License Compliance (NFR-10)**:
   - Original Java/OSGi/configuration code uses Apache-2.0.
   - When bundling `bpmn-js`, NEVER remove, hide, resize, or obscure the `bpmn.io` watermark.

## Build and Verification
- Frontend renderer assets: `plugins/com.bpmnstudio.renderer/frontend` (`npm ci && npm run build`)
- Full Eclipse/Tycho build, tests, and p2 update site: `mvnw.cmd clean verify` (or `mvn clean verify`)
- Do not mark requirements complete without running the actual build and automated tests.
