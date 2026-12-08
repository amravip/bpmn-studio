# ADR-003: XML Security and Zero-Loss Round-Trip Preservation Strategy

**Status:** Accepted  
**Date:** 2026-12-08  
**Spec Reference:** FR-04, NFR-04, NFR-08

## 1. Security Hardening (`XmlSecurity`)

All BPMN XML parsing uses a strictly hardened JAXP `DocumentBuilderFactory`:
- `http://apache.org/xml/features/disallow-doctype-decl = true` (blocks all DTDs and XXE attacks)
- `http://xml.org/sax/features/external-general-entities = false`
- `http://xml.org/sax/features/external-parameter-entities = false`
- `http://apache.org/xml/features/nonvalidating/load-external-dtd = false`
- `XMLConstants.FEATURE_SECURE_PROCESSING = true`
- `XMLConstants.ACCESS_EXTERNAL_DTD = ""` and `XMLConstants.ACCESS_EXTERNAL_SCHEMA = ""`
- `setXIncludeAware(false)` and `setExpandEntityReferences(false)`
- Hard size cap (default 25 MiB) and maximum XML element nesting depth check (default 128 levels) enforced prior to model activation.

## 2. Byte-Identical No-Op Save

When `BpmnDocument` is loaded from bytes:
- The raw original `byte[]` and detected charset/encoding are retained alongside the parsed DOM.
- A `dirty` flag tracks whether any semantic or diagram command has modified the document.
- If `save()` is invoked when `!dirty`, the exact original bytes are written back unchanged.

## 3. Preservation Across Graphical and Property Edits

When an edit occurs:
1. **Direct DOM Commands (Properties / Quick Fixes / Structure):** Commands mutate only the targeted attribute or child node in the authoritative W3C DOM. All sibling nodes, comments, CDATA sections, `extensionElements`, unknown vendor attributes, namespace declarations (including unused prefixes referenced inside QName attribute values), and unrelated BPMNDI shapes/edges remain untouched.
2. **Canvas Edits from `bpmn-js` (`XmlPreservationMerger`):**
   - `bpmn-js` exports updated XML after a canvas mutation.
   - `XmlPreservationMerger` parses the exported XML securely and reconciles it against the authoritative DOM:
     - Preserves root-level `xmlns:*` declarations from the original document (especially prefixes referenced in QName attributes like `tns:MyType` or `drools:dtype`).
     - Preserves original non-process root elements that `bpmn-js` does not author (e.g., `choreography`, `conversation`, custom vendor root elements).
     - For every surviving element matched by `id`, preserves original unknown namespace attributes, original `extensionElements` subtrees not explicitly replaced, XML comments, and CDATA expression wrappers.
     - Updates geometry (`BPMNDiagram` / `BPMNPlane` / `BPMNShape` / `BPMNEdge`) and newly added/deleted/reconnected BPMN elements cleanly.
3. **Lossy-Save Protection:**
   - Before accepting a merge from the graphical renderer, `BpmnDocument` verifies that preserved custom namespaces and protected non-process root subtrees remain intact.
   - If a file contains malformed XML or constructs marked unsafe for graphical round-trip, the editor opens in read-only graphical mode (with XML source access) and blocks graphical save with an actionable explanation.
4. **Atomic Persistence:**
   - Serialization writes to an in-memory `ByteArrayOutputStream` and validates well-formedness BEFORE writing to the Eclipse `IFile` via `IFile.setContents(...)`, preventing partial or truncated files on error.
