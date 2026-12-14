package com.bpmnstudio.runtime.sample;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.ElementEditCommand;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.xml.BpmnNamespaces;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;

/**
 * Sample third-party BPMN 2.0 target runtime demonstrating zero-core-modification extensibility (FR-08):
 * adds custom namespace {@code acme}, custom task {@code AcmeAuditTask}, property {@code acme:auditLevel},
 * palette customization, and runtime validator.
 */
public final class AcmeSampleRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.sample.acme";
    public static final String NS_ACME = "http://example.org/acme/bpmn/1.0";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "Acme Sample Engine 1.0 (SDK Example)";
    }

    @Override
    public String getEngineVersionRange() {
        return "1.0.x";
    }

    @Override
    public String getDescription() {
        return "Reference third-party runtime demonstrating custom namespaces, tasks, properties, palette, and validation without core edits.";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of("acme", NS_ACME);
    }

    @Override
    public RuntimeDetectionResult detect(BpmnDocument document) {
        if (document != null && document.getNamespaceDeclarations().containsValue(NS_ACME)) {
            return new RuntimeDetectionResult(95, "Found Acme namespace: " + NS_ACME);
        }
        return RuntimeDetectionResult.NONE;
    }

    /**
     * Demo of the engine property sections: on a service task, a handler class in {@code acme:handler} and a table of
     * {@code acme:param} children inside {@code bpmn:extensionElements}.
     */
    @Override
    public List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        Element element = document.findElementById(elementId);
        if (element == null || !"serviceTask".equals(element.getLocalName())) {
            return List.of();
        }
        return List.of(new PropertySection("acme.wiring", "Acme Wiring", List.of(
                new PropertyField.ClassField("Handler class",
                        "Runnable that the Acme engine invokes for this task (acme:handler). The class must implement"
                                + " java.lang.Runnable. Example: `com.example.acme.AuditHandler`.",
                        List.of("java.lang.Runnable"),
                        () -> handler(document, elementId),
                        value -> setHandler(document, elementId, value.trim())),
                new PropertyField.TableField("Acme Parameters",
                        "Parameters passed to the Acme engine as acme:param elements in the extension elements of the task."
                                + " Each row is one parameter; order is kept. Example: a text parameter named `timeout`"
                                + " with the value `30`.",
                        PARAM_COLUMNS, null,
                        () -> readParams(document, elementId),
                        rows -> writeParams(document, elementId, rows)))));
    }

    private static final String ACME_HANDLER = "handler";
    private static final String PARAM = "param";
    private static final List<PropertyField.Column> PARAM_COLUMNS = List.of(
            PropertyField.Column.of("name", "Name", PropertyField.ColumnKind.TEXT,
                    "Name of the parameter, unique within the task. Example: `timeout`."),
            PropertyField.Column.of("value", "Value", PropertyField.ColumnKind.EXPRESSION,
                    "Value of the parameter: text, or an expression that is evaluated when the task runs. Example: `${order.id}`."),
            new PropertyField.Column("kind", "Kind", "How the value is interpreted: as plain text, as an expression,"
                    + " or as the name of a Java class (then Value is replaced by Class). Example: Expression.",
                    PropertyField.ColumnKind.CHOICE,
                    List.of(new Choice("text", "Text"), new Choice("expression", "Expression"),
                            new Choice("class", "Java class")),
                    List.of(), true, true, null, Set.of()),
            new PropertyField.Column("class", "Class", "Java class that provides the value, used when Kind is Java class."
                    + " Example: `com.example.acme.OrderIdProvider`.",
                    PropertyField.ColumnKind.CLASS, List.of(), List.of(), true, false, "kind", Set.of("class")));

    private static String handler(BpmnDocument document, String elementId) {
        Element el = document.findElementById(elementId);
        return el == null ? "" : el.getAttributeNS(NS_ACME, ACME_HANDLER);
    }

    private static ICommand setHandler(BpmnDocument document, String elementId, String value) {
        if (value.equals(handler(document, elementId))) {
            return null;
        }
        return new SetAttributeCommand(document, elementId, NS_ACME, "acme:" + ACME_HANDLER, ACME_HANDLER,
                value.isEmpty() ? null : value);
    }

    private static List<Row> readParams(BpmnDocument document, String elementId) {
        List<Row> rows = new ArrayList<>();
        Element ext = extensionElements(document, elementId);
        if (ext == null) {
            return rows;
        }
        for (Node n = ext.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element p && NS_ACME.equals(p.getNamespaceURI()) && PARAM.equals(p.getLocalName())) {
                Map<String, String> cells = new LinkedHashMap<>();
                for (PropertyField.Column column : PARAM_COLUMNS) {
                    cells.put(column.key(), p.getAttribute(column.key()));
                }
                rows.add(new Row(cells));
            }
        }
        return rows;
    }

    /** Replaces the acme:param children with the rows. Cells of hidden columns are "" and are not written. */
    private static ICommand writeParams(BpmnDocument document, String elementId, List<Row> rows) {
        if (readParams(document, elementId).equals(rows)) {
            return null;
        }
        return new ElementEditCommand(document, "Edit Acme Parameters", elementId, el -> {
            Element ext = BpmnXml.findChild(el, "extensionElements");
            if (ext == null) {
                ext = createExtensionElements(el);
            }
            for (Node n = ext.getFirstChild(); n != null; ) {
                Node next = n.getNextSibling();
                if (n instanceof Element p && NS_ACME.equals(p.getNamespaceURI()) && PARAM.equals(p.getLocalName())) {
                    ext.removeChild(p);
                }
                n = next;
            }
            for (Row row : rows) {
                Element param = el.getOwnerDocument().createElementNS(NS_ACME, "acme:" + PARAM);
                for (PropertyField.Column column : PARAM_COLUMNS) {
                    String value = row.get(column.key());
                    if (!value.isEmpty()) {
                        param.setAttribute(column.key(), value);
                    }
                }
                ext.appendChild(param);
            }
            if (!hasElementChildren(ext)) {
                el.removeChild(ext);
            }
        });
    }

    private static Element extensionElements(BpmnDocument document, String elementId) {
        Element el = document.findElementById(elementId);
        return el == null ? null : BpmnXml.findChild(el, "extensionElements");
    }

    /** Creates bpmn:extensionElements directly after any documentation children, as the schema orders them. */
    private static Element createExtensionElements(Element owner) {
        String prefix = owner.getPrefix();
        Element ext = owner.getOwnerDocument().createElementNS(BpmnNamespaces.BPMN2,
                prefix == null ? "extensionElements" : prefix + ":extensionElements");
        Element lastDocumentation = null;
        for (Element child : BpmnXml.bpmnChildren(owner)) {
            if ("documentation".equals(child.getLocalName())) {
                lastDocumentation = child;
            }
        }
        Node anchor = lastDocumentation != null ? lastDocumentation.getNextSibling() : owner.getFirstChild();
        owner.insertBefore(ext, anchor);
        return ext;
    }

    private static boolean hasElementChildren(Element parent) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of(
                new PropertyDescriptor(
                        "acme.auditLevel",
                        "Acme Audit Level",
                        "Acme Compliance",
                        NS_ACME,
                        "acme:auditLevel",
                        "auditLevel",
                        PropertyDescriptor.FieldType.ENUM,
                        "MEDIUM",
                        List.of("LOW", "MEDIUM", "HIGH"),
                        Set.of("task", "serviceTask", "userTask"),
                        "Verbosity of the Acme compliance audit trail for this step (acme:auditLevel). HIGH records the"
                                + " most detail. Example: `HIGH` for a payment step.")
        );
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks() {
        return List.of(new CustomTaskDescriptor(
                "acme.auditTask",
                "Acme Audit Checkpoint",
                "Acme Custom Tasks",
                "serviceTask",
                Map.of("acme:audit", "true", "acme:auditLevel", "HIGH"),
                Map.of("auditPayload", "java.lang.String"),
                Map.of("auditId", "java.lang.String"),
                "Records a signed compliance audit checkpoint"));
    }

    @Override
    public List<PaletteEntryDescriptor> getPaletteEntries() {
        return List.of(new PaletteEntryDescriptor(
                "palette.acme.auditTask",
                "Acme Custom Tasks",
                "Acme Audit Checkpoint",
                "serviceTask",
                "acme.auditTask",
                Map.of("acme:audit", "true", "acme:auditLevel", "HIGH")));
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return List.of(doc -> {
            List<ValidationIssue> issues = new ArrayList<>();
            for (Element el : doc.getAllElements()) {
                if ("true".equalsIgnoreCase(el.getAttributeNS(NS_ACME, "audit"))) {
                    String level = el.getAttributeNS(NS_ACME, "auditLevel");
                    if (level == null || level.isBlank()) {
                        issues.add(ValidationIssue.error(
                                "acme.audit.missingLevel",
                                ValidationCategory.RUNTIME,
                                el.getAttribute("id"),
                                "Acme audited task '" + el.getAttribute("id") + "' requires acme:auditLevel (LOW, MEDIUM, or HIGH)."));
                    }
                }
            }
            return issues;
        });
    }
}
