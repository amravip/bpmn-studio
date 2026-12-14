package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Engine-neutral process variables, written in one of two BPMN styles.
 *
 * <ul>
 * <li>{@link Style#PROPERTY}: {@code <bpmn:property id="amount" name="amount" itemSubjectRef="_amountItem"/>}
 * with a root {@code itemDefinition} whose {@code structureRef} is the Java type (jBPM and generic).</li>
 * <li>{@link Style#DATA_OBJECT}: {@code <bpmn:dataObject id="order" name="order" itemSubjectRef="xsd:string"/>}
 * with the XSD type. An optional initial value is a vendor child {@code <prefix:value>} of
 * {@code extensionElements} in the caller's namespace (Activiti and Flowable).</li>
 * </ul>
 *
 * <p>Writes run as one {@link DocumentEditCommand}, so undo restores the definitions in one step. Elements are
 * reused through the row's hidden {@code _ref}, so unknown attributes and extension children survive.
 */
public final class ProcessVariables {

    /** BPMN representation of a process variable. */
    public enum Style {
        PROPERTY("property"),
        DATA_OBJECT("dataObject");

        private final String tag;

        Style(String tag) {
            this.tag = tag;
        }

        /** BPMN element local name, {@code property} or {@code dataObject}. */
        public String tag() {
            return tag;
        }
    }

    static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";
    private static final String VALUE = "value";
    private static final String ITEM_REF = "itemSubjectRef";

    /**
     * One process variable. {@code type} is a Java type for {@link Style#PROPERTY} and an XSD type
     * (for example {@code xsd:string}) or a Java type for {@link Style#DATA_OBJECT}. {@code ref} is the index of
     * the existing element to reuse, or -1 for a new one.
     */
    public record Variable(String name, String type, String initialValue, int ref) {

        public Variable {
            name = name == null ? "" : name.trim();
            type = type == null ? "" : type.trim();
            initialValue = initialValue == null ? "" : initialValue;
        }

        /** Row for the properties table: cells name, type, value and the hidden {@code _ref}. */
        public Row toRow() {
            Map<String, String> cells = Map.of("name", name, "type", type, "value", initialValue);
            return ref >= 0 ? TableRows.withRef(cells, List.of(), ref) : new Row(cells);
        }

        public static Variable fromRow(Row row) {
            return new Variable(row.get("name"), row.get("type"), row.get("value"),
                    TableRows.refIndex(row, Integer.MAX_VALUE));
        }
    }

    private ProcessVariables() {
    }

    /**
     * Variables declared on the process in the given style, in document order. {@code valueNs} is the vendor
     * namespace of the initial value element, or null to ignore initial values.
     */
    public static List<Variable> read(BpmnDocument doc, String processId, Style style, String valueNs) {
        Objects.requireNonNull(doc, "doc");
        List<Variable> out = new ArrayList<>();
        Element process = process(doc, processId);
        if (process == null) {
            return out;
        }
        List<Element> els = BpmnXml.findChildren(process, style.tag());
        for (int i = 0; i < els.size(); i++) {
            Element el = els.get(i);
            String name = nameOf(el);
            String type = style == Style.PROPERTY
                    ? ItemDefinitions.structureOf(doc, el.getAttribute(ITEM_REF))
                    : el.getAttribute(ITEM_REF);
            String value = valueNs == null ? "" : initialValueOf(el, valueNs);
            out.add(new Variable(name, type, value, i));
        }
        return out;
    }

    /**
     * Writes the variable list of a process as one undoable command. Variables with a valid {@code ref} reuse
     * that element. Removed elements are deleted, and item definitions that become unreferenced are removed.
     *
     * @throws IllegalArgumentException when an initial value is given without a {@code valueNs}
     */
    public static ICommand write(BpmnDocument doc, String processId, Style style, String valueNs,
                                 String valuePrefix, List<Variable> variables) {
        Objects.requireNonNull(doc, "doc");
        Objects.requireNonNull(style, "style");
        List<Variable> vars = List.copyOf(variables);
        for (Variable v : vars) {
            if (!v.initialValue().isBlank() && valueNs == null) {
                throw new IllegalArgumentException("No vendor namespace for the initial value of " + v.name());
            }
        }
        return new DocumentEditCommand(doc, "Set process variables", defs -> {
            Element process = process(doc, processId);
            if (process == null) {
                throw new IllegalStateException("Process not found: " + processId);
            }
            List<Element> originals = BpmnXml.findChildren(process, style.tag());
            Set<String> oldItems = new LinkedHashSet<>();
            for (Element o : originals) {
                if (!o.getAttribute(ITEM_REF).isBlank()) {
                    oldItems.add(o.getAttribute(ITEM_REF));
                }
            }
            Set<Element> kept = new HashSet<>();
            Set<Integer> used = new HashSet<>();
            for (Variable v : vars) {
                Element el = v.ref() >= 0 && v.ref() < originals.size() && used.add(v.ref())
                        ? originals.get(v.ref()) : BpmnXml.createChild(process, style.tag());
                if (el.getAttribute("id").isBlank()) {
                    el.setAttribute("id", uniqueId(doc, ItemDefinitions.safeId(v.name())));
                }
                applyVariable(doc, el, style, v, valueNs, valuePrefix);
                kept.add(el);
            }
            for (Element o : originals) {
                if (!kept.contains(o)) {
                    BpmnXml.removeFormatted(process, o);
                }
            }
            ItemDefinitions.pruneUnreferenced(doc, oldItems);
        });
    }

    /** Names a process declares, as used by expressions: {@code name}, or the id when the name is blank. */
    public static List<String> declaredNames(BpmnDocument doc, String processId) {
        List<String> out = new ArrayList<>();
        Element process = process(doc, processId);
        if (process == null) {
            return out;
        }
        for (Element c : BpmnXml.bpmnChildren(process)) {
            if ("property".equals(c.getLocalName()) || "dataObject".equals(c.getLocalName())) {
                out.add(nameOf(c));
            }
        }
        return out;
    }

    /** Id of the process variable with the given name (or id), or null when it is not declared. */
    public static String idFor(Element process, String name) {
        if (process == null || name == null) {
            return null;
        }
        for (Element c : BpmnXml.bpmnChildren(process)) {
            if (("property".equals(c.getLocalName()) || "dataObject".equals(c.getLocalName()))
                    && name.equals(nameOf(c))) {
                return c.getAttribute("id");
            }
        }
        return null;
    }

    /**
     * XSD type used by a {@link Style#DATA_OBJECT} for a Java type: {@code String} to {@code xsd:string},
     * {@code Integer} or {@code int} to {@code xsd:int}, {@code Long}, {@code Double}, {@code Boolean},
     * {@code java.util.Date} to {@code xsd:datetime} (the spelling the Activiti and Flowable converters read).
     * Anything else, and a blank type, maps to {@code xsd:string}.
     * A type that already starts with {@code xsd:} is returned unchanged.
     */
    public static String xsdTypeFor(String type) {
        String t = type == null ? "" : type.trim();
        if (t.startsWith("xsd:")) {
            return t;
        }
        return switch (t) {
            case "Integer", "int", "java.lang.Integer" -> "xsd:int";
            case "Long", "long", "java.lang.Long" -> "xsd:long";
            case "Double", "double", "java.lang.Double" -> "xsd:double";
            case "Boolean", "boolean", "java.lang.Boolean" -> "xsd:boolean";
            case "java.util.Date", "Date" -> "xsd:datetime";
            default -> "xsd:string";
        };
    }

    /** Readable Java-style label of an XSD type, for display; other types are returned unchanged. */
    public static String displayType(String type) {
        if (type == null || type.isBlank()) {
            return "";
        }
        return switch (type.trim()) {
            case "xsd:string" -> "String";
            case "xsd:int" -> "Integer";
            case "xsd:long" -> "Long";
            case "xsd:double" -> "Double";
            case "xsd:boolean" -> "Boolean";
            case "xsd:datetime" -> "java.util.Date";
            default -> type.trim();
        };
    }

    /**
     * Declares a variable that does not exist yet, inside a running definitions mutation. Used by
     * {@link DataMappings} so that a mapping and its declaration share one undo step.
     */
    static void declare(BpmnDocument doc, Element process, String name, String type, Style style) {
        Element el = BpmnXml.createChild(process, style.tag());
        el.setAttribute("id", uniqueId(doc, ItemDefinitions.safeId(name)));
        applyVariable(doc, el, style, new Variable(name, type, "", -1), null, null);
    }

    // ------------------------------------------------------------ internals

    private static void applyVariable(BpmnDocument doc, Element el, Style style, Variable v, String valueNs,
                                      String valuePrefix) {
        el.setAttribute("name", v.name());
        if (style == Style.PROPERTY) {
            String item = v.type().isBlank() ? null
                    : ItemDefinitions.ensure(doc, "_" + ItemDefinitions.safeId(v.name()) + "Item", v.type());
            setOrRemove(el, ITEM_REF, item);
        } else {
            el.setAttribute(ITEM_REF, prefixedXsd(el.getOwnerDocument().getDocumentElement(),
                    xsdTypeFor(v.type())));
        }
        if (valueNs != null) {
            writeInitialValue(el, valueNs, valuePrefix, v.initialValue());
        }
    }

    private static void writeInitialValue(Element el, String valueNs, String valuePrefix, String value) {
        Element ext = ExtensionElements.find(el);
        if (value.isBlank() && ext == null) {
            return;
        }
        if (ext == null) {
            ext = ExtensionElements.ensure(el);
        }
        for (Element old : ExtensionElements.children(ext, valueNs, VALUE)) {
            BpmnXml.removeFormatted(ext, old);
        }
        if (!value.isBlank()) {
            Element created = VendorNamespace.createElement(ext, valueNs, valuePrefix, VALUE);
            created.setTextContent(value);
            BpmnXml.insertFormatted(ext, created, null);
        }
        if (ExtensionElements.isEmpty(ext)) {
            BpmnXml.removeFormatted(el, ext);
        }
    }

    /** Prefix bound to the XSD namespace on definitions, declared as {@code xsd} when none is. */
    private static String prefixedXsd(Element defs, String xsdType) {
        String local = xsdType.substring(xsdType.indexOf(':') + 1);
        NamedNodeMap attrs = defs.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (a.getName().startsWith("xmlns:") && XSD_NS.equals(a.getValue())) {
                return a.getName().substring("xmlns:".length()) + ":" + local;
            }
        }
        defs.setAttributeNS(BpmnNamespaces.XMLNS, "xmlns:xsd", XSD_NS);
        return "xsd:" + local;
    }

    private static String uniqueId(BpmnDocument doc, String base) {
        if (doc.findElementById(base) == null) {
            return base;
        }
        return RootElements.nextId(doc, base);
    }

    private static void setOrRemove(Element el, String attr, String value) {
        if (value == null) {
            el.removeAttribute(attr);
        } else {
            el.setAttribute(attr, value);
        }
    }

    private static String nameOf(Element el) {
        String name = el.getAttribute("name").trim();
        return name.isEmpty() ? el.getAttribute("id") : name;
    }

    private static String initialValueOf(Element el, String valueNs) {
        Element ext = ExtensionElements.find(el);
        if (ext == null) {
            return "";
        }
        List<Element> values = ExtensionElements.children(ext, valueNs, VALUE);
        return values.isEmpty() ? "" : values.get(0).getTextContent();
    }

    private static Element process(BpmnDocument doc, String processId) {
        if (processId == null || processId.isBlank()) {
            return null;
        }
        Element el = doc.findElementById(processId);
        return el != null && "process".equals(el.getLocalName()) ? el : null;
    }
}
