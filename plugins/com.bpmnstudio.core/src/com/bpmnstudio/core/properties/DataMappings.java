package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.PropertyField.Row;

/**
 * Engine-neutral data input and output mappings of an activity, written as BPMN {@code ioSpecification}
 * and data associations.
 *
 * <ul>
 * <li>An input maps a process variable ({@link MappingKind#VARIABLE}, a {@code sourceRef}), a constant
 * ({@link MappingKind#VALUE}, an {@code assignment} whose {@code from} is the value and whose {@code to} is the
 * data input id), or nothing ({@link MappingKind#NONE}).</li>
 * <li>An output maps its {@code sourceRef} (the data output) to a process variable ({@code targetRef}), or to
 * nothing.</li>
 * </ul>
 *
 * <p>Writing keeps exactly one {@code inputSet} and one {@code outputSet} whenever any data element exists, as the
 * XSD requires, and removes {@code ioSpecification} entirely when none is left. A mapping whose variable is not
 * declared on the process declares it in the same command, with the row's type.
 */
public final class DataMappings {

    /** How an input receives its value. */
    public enum MappingKind {
        VARIABLE,
        VALUE,
        NONE
    }

    private static final String IO = "ioSpecification";
    private static final String IN = "dataInput";
    private static final String OUT = "dataOutput";
    private static final String IN_ASSOC = "dataInputAssociation";
    private static final String OUT_ASSOC = "dataOutputAssociation";
    private static final String DEFAULT_DECLARED_TYPE = "Object";

    private DataMappings() {
    }

    /**
     * One data input. {@code ref} is the index of the existing data input to reuse, or -1. {@code variable} is
     * used for {@link MappingKind#VARIABLE}, {@code value} for {@link MappingKind#VALUE}.
     */
    public record Input(String name, String type, MappingKind mapping, String variable, String value, int ref) {

        public Input {
            name = name == null ? "" : name.trim();
            type = type == null ? "" : type.trim();
            mapping = mapping == null ? MappingKind.NONE : mapping;
            variable = variable == null ? "" : variable.trim();
            value = value == null ? "" : value;
        }

        public Row toRow() {
            Map<String, String> cells = Map.of("name", name, "type", type, "mapping", mapping.name(),
                    "variable", variable, "value", value);
            return ref >= 0 ? TableRows.withRef(cells, List.of(), ref) : new Row(cells);
        }

        public static Input fromRow(Row row) {
            String v = row.get("variable");
            String val = row.get("value");
            MappingKind kind;
            try {
                kind = row.get("mapping").isBlank() ? inferKind(v, val)
                        : MappingKind.valueOf(row.get("mapping").trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                kind = inferKind(v, val);
            }
            return new Input(row.get("name"), row.get("type"), kind, v, val,
                    TableRows.refIndex(row, Integer.MAX_VALUE));
        }

        private static MappingKind inferKind(String variable, String value) {
            return !variable.isBlank() ? MappingKind.VARIABLE
                    : !value.isBlank() ? MappingKind.VALUE : MappingKind.NONE;
        }
    }

    /**
     * One data output. {@code variable} is the process variable that receives the value, blank for none.
     * {@code ref} is the index of the existing data output to reuse, or -1.
     */
    public record Output(String name, String type, String variable, int ref) {

        public Output {
            name = name == null ? "" : name.trim();
            type = type == null ? "" : type.trim();
            variable = variable == null ? "" : variable.trim();
        }

        public Row toRow() {
            Map<String, String> cells = Map.of("name", name, "type", type, "variable", variable);
            return ref >= 0 ? TableRows.withRef(cells, List.of(), ref) : new Row(cells);
        }

        public static Output fromRow(Row row) {
            return new Output(row.get("name"), row.get("type"), row.get("variable"),
                    TableRows.refIndex(row, Integer.MAX_VALUE));
        }
    }

    /** Data inputs of an activity in document order. Empty when the element is unknown or has no inputs. */
    public static List<Input> inputs(BpmnDocument doc, String activityId, DataTypeStrategy types) {
        Objects.requireNonNull(doc, "doc");
        List<Input> out = new ArrayList<>();
        Element act = element(doc, activityId);
        Element io = act == null ? null : BpmnXml.findChild(act, IO);
        if (io == null) {
            return out;
        }
        List<Element> assocs = BpmnXml.findChildren(act, IN_ASSOC);
        List<Element> ins = BpmnXml.findChildren(io, IN);
        for (int i = 0; i < ins.size(); i++) {
            Element in = ins.get(i);
            String id = in.getAttribute("id");
            Element assoc = assocTargeting(assocs, "targetRef", id);
            MappingKind kind = MappingKind.NONE;
            String variable = "";
            String value = "";
            if (assoc != null) {
                String source = textOf(assoc, "sourceRef");
                Element assign = BpmnXml.findChild(assoc, "assignment");
                Element from = assign == null ? null : BpmnXml.findChild(assign, "from");
                if (!source.isEmpty()) {
                    kind = MappingKind.VARIABLE;
                    variable = source;
                } else if (from != null) {
                    kind = MappingKind.VALUE;
                    value = from.getTextContent();
                }
            }
            out.add(new Input(in.getAttribute("name"), types.read(doc, in), kind, variable, value, i));
        }
        return out;
    }

    /** Data outputs of an activity in document order. Empty when the element is unknown or has no outputs. */
    public static List<Output> outputs(BpmnDocument doc, String activityId, DataTypeStrategy types) {
        Objects.requireNonNull(doc, "doc");
        List<Output> out = new ArrayList<>();
        Element act = element(doc, activityId);
        Element io = act == null ? null : BpmnXml.findChild(act, IO);
        if (io == null) {
            return out;
        }
        List<Element> assocs = BpmnXml.findChildren(act, OUT_ASSOC);
        List<Element> outs = BpmnXml.findChildren(io, OUT);
        for (int i = 0; i < outs.size(); i++) {
            Element o = outs.get(i);
            Element assoc = assocTargeting(assocs, "sourceRef", o.getAttribute("id"));
            String variable = assoc == null ? "" : textOf(assoc, "targetRef");
            out.add(new Output(o.getAttribute("name"), types.read(doc, o), variable, i));
        }
        return out;
    }

    /** Inputs and outputs with the default {@link ItemDefinitionTypes} strategy. */
    public static List<Input> inputs(BpmnDocument doc, String activityId) {
        return inputs(doc, activityId, ItemDefinitionTypes.INSTANCE);
    }

    /** Outputs with the default {@link ItemDefinitionTypes} strategy. */
    public static List<Output> outputs(BpmnDocument doc, String activityId) {
        return outputs(doc, activityId, ItemDefinitionTypes.INSTANCE);
    }

    /**
     * Writes the complete input and output list of an activity as one undoable command, using the default type
     * strategy. Undeclared variables are declared on the enclosing process as {@link ProcessVariables.Style#PROPERTY}.
     */
    public static ICommand write(BpmnDocument doc, String activityId, List<Input> inputs, List<Output> outputs) {
        return write(doc, activityId, inputs, outputs, ItemDefinitionTypes.INSTANCE, ProcessVariables.Style.PROPERTY);
    }

    /**
     * Writes the complete input and output list of an activity as one undoable command.
     *
     * @param types reads and writes the type of each data element
     * @param declareStyle style used when a mapped variable is not declared on the process yet
     */
    public static ICommand write(BpmnDocument doc, String activityId, List<Input> inputs, List<Output> outputs,
                                 DataTypeStrategy types, ProcessVariables.Style declareStyle) {
        Objects.requireNonNull(doc, "doc");
        Objects.requireNonNull(types, "types");
        Objects.requireNonNull(declareStyle, "declareStyle");
        List<Input> ins = List.copyOf(inputs);
        List<Output> outs = List.copyOf(outputs);
        return new DocumentEditCommand(doc, "Set data mappings",
                defs -> apply(doc, activityId, ins, outs, types, declareStyle));
    }

    // ------------------------------------------------------------ internals

    private static void apply(BpmnDocument doc, String activityId, List<Input> inputs, List<Output> outputs,
                              DataTypeStrategy types, ProcessVariables.Style declareStyle) {
        Element act = element(doc, activityId);
        if (act == null) {
            throw new IllegalStateException("Element not found: " + activityId);
        }
        Element io = BpmnXml.findChild(act, IO);
        List<Element> oldIns = io == null ? List.of() : BpmnXml.findChildren(io, IN);
        List<Element> oldOuts = io == null ? List.of() : BpmnXml.findChildren(io, OUT);
        List<Element> oldInAssoc = BpmnXml.findChildren(act, IN_ASSOC);
        List<Element> oldOutAssoc = BpmnXml.findChildren(act, OUT_ASSOC);
        Set<String> oldTypes = new LinkedHashSet<>();
        for (Element e : concat(oldIns, oldOuts)) {
            if (!e.getAttribute("itemSubjectRef").isBlank()) {
                oldTypes.add(e.getAttribute("itemSubjectRef"));
            }
        }

        if (inputs.isEmpty() && outputs.isEmpty()) {
            for (Element a : concat(oldInAssoc, oldOutAssoc)) {
                BpmnXml.removeFormatted(act, a);
            }
            if (io != null) {
                BpmnXml.removeFormatted(act, io);
            }
            ItemDefinitions.pruneUnreferenced(doc, oldTypes);
            return;
        }

        Element process = ExpressionVariables.enclosingProcess(act);
        if (process != null) {
            for (Input in : inputs) {
                declareIfMissing(doc, process, in.mapping() == MappingKind.VARIABLE ? in.variable() : "",
                        in.type(), declareStyle);
            }
            for (Output out : outputs) {
                declareIfMissing(doc, process, out.variable(), out.type(), declareStyle);
            }
        }

        Element ioSpec = io != null ? io : BpmnXml.ensureChild(act, IO);
        Set<Element> usedIns = identitySet();
        List<Element> newIns = new ArrayList<>();
        Set<Element> usedInAssoc = identitySet();
        for (Input in : inputs) {
            Element el = reuse(oldIns, in.ref(), usedIns);
            if (el == null) {
                el = BpmnXml.createChild(ioSpec, IN);
                el.setAttribute("id", uniqueId(doc, act.getAttribute("id") + "_" + ItemDefinitions.safeId(in.name())
                        + "Input"));
            }
            setName(el, in.name());
            types.write(doc, el, in.type());
            newIns.add(el);
            String id = el.getAttribute("id");
            if (in.mapping() == MappingKind.NONE || (in.mapping() == MappingKind.VARIABLE && in.variable().isBlank())) {
                continue;
            }
            Element assoc = takeAssoc(oldInAssoc, usedInAssoc, "targetRef", id);
            if (assoc == null) {
                assoc = BpmnXml.createChild(act, IN_ASSOC);
            }
            BpmnXml.removeChildrenFormatted(assoc, "sourceRef");
            BpmnXml.removeChildrenFormatted(assoc, "assignment");
            if (in.mapping() == MappingKind.VARIABLE) {
                setText(BpmnXml.createChild(assoc, "sourceRef"), variableRef(process, in.variable()));
            } else {
                Element assign = BpmnXml.createChild(assoc, "assignment");
                BpmnXml.writeExpression(assign, "from", in.value(), null);
                BpmnXml.writeExpression(assign, "to", id, null);
            }
            setText(singleChild(assoc, "targetRef"), id);
        }
        for (Element stale : oldIns) {
            if (!usedIns.contains(stale)) {
                BpmnXml.removeFormatted(ioSpec, stale);
            }
        }
        for (Element stale : oldInAssoc) {
            if (!usedInAssoc.contains(stale)) {
                BpmnXml.removeFormatted(act, stale);
            }
        }

        Set<Element> usedOuts = identitySet();
        List<Element> newOuts = new ArrayList<>();
        Set<Element> usedOutAssoc = identitySet();
        for (Output out : outputs) {
            Element el = reuse(oldOuts, out.ref(), usedOuts);
            if (el == null) {
                el = BpmnXml.createChild(ioSpec, OUT);
                el.setAttribute("id", uniqueId(doc, act.getAttribute("id") + "_" + ItemDefinitions.safeId(out.name())
                        + "Output"));
            }
            setName(el, out.name());
            types.write(doc, el, out.type());
            newOuts.add(el);
            if (out.variable().isBlank()) {
                continue;
            }
            Element assoc = takeAssoc(oldOutAssoc, usedOutAssoc, "sourceRef", el.getAttribute("id"));
            if (assoc == null) {
                assoc = BpmnXml.createChild(act, OUT_ASSOC);
            }
            setText(singleChild(assoc, "sourceRef"), el.getAttribute("id"));
            setText(singleChild(assoc, "targetRef"), variableRef(process, out.variable()));
        }
        for (Element stale : oldOuts) {
            if (!usedOuts.contains(stale)) {
                BpmnXml.removeFormatted(ioSpec, stale);
            }
        }
        for (Element stale : oldOutAssoc) {
            if (!usedOutAssoc.contains(stale)) {
                BpmnXml.removeFormatted(act, stale);
            }
        }

        rebuildSet(ioSpec, "inputSet", "dataInputRefs", newIns);
        rebuildSet(ioSpec, "outputSet", "dataOutputRefs", newOuts);
        ItemDefinitions.pruneUnreferenced(doc, oldTypes);
    }

    private static void rebuildSet(Element ioSpec, String setName, String refName, List<Element> elements) {
        Element set = BpmnXml.ensureChild(ioSpec, setName);
        for (Element extra : BpmnXml.findChildren(ioSpec, setName)) {
            if (extra != set) {
                BpmnXml.removeFormatted(ioSpec, extra);
            }
        }
        BpmnXml.removeChildrenFormatted(set, refName);
        for (Element el : elements) {
            setText(BpmnXml.createChild(set, refName), el.getAttribute("id"));
        }
    }

    private static void declareIfMissing(BpmnDocument doc, Element process, String variable, String type,
                                         ProcessVariables.Style style) {
        if (variable == null || variable.isBlank()) {
            return;
        }
        if (ProcessVariables.idFor(process, variable) == null) {
            ProcessVariables.declare(doc, process, variable,
                    type == null || type.isBlank() ? DEFAULT_DECLARED_TYPE : type, style);
        }
    }

    /** Id of the declared variable with that name, or the raw name when the process does not declare it. */
    private static String variableRef(Element process, String variable) {
        String id = process == null ? null : ProcessVariables.idFor(process, variable);
        return id == null ? variable : id;
    }

    private static Element reuse(List<Element> originals, int ref, Set<Element> used) {
        if (ref < 0 || ref >= originals.size()) {
            return null;
        }
        Element el = originals.get(ref);
        return used.add(el) ? el : null;
    }

    /** Existing association with the given reference child equal to {@code id}, not yet claimed. */
    private static Element takeAssoc(List<Element> assocs, Set<Element> used, String refName, String id) {
        for (Element a : assocs) {
            if (!used.contains(a) && id.equals(textOf(a, refName))) {
                used.add(a);
                return a;
            }
        }
        return null;
    }

    private static Element assocTargeting(List<Element> assocs, String refName, String id) {
        for (Element a : assocs) {
            if (id.equals(textOf(a, refName))) {
                return a;
            }
        }
        return null;
    }

    /** First child with the given name, created when missing (singleton reference). */
    private static Element singleChild(Element owner, String name) {
        return BpmnXml.ensureChild(owner, name);
    }

    private static void setName(Element el, String name) {
        if (name == null || name.isBlank()) {
            el.removeAttribute("name");
        } else {
            el.setAttribute("name", name);
        }
    }

    private static void setText(Element el, String text) {
        while (el.hasChildNodes()) {
            el.removeChild(el.getFirstChild());
        }
        el.setTextContent(text);
    }

    private static String textOf(Element owner, String childName) {
        Element c = BpmnXml.findChild(owner, childName);
        return c == null ? "" : c.getTextContent().trim();
    }

    private static String uniqueId(BpmnDocument doc, String base) {
        return doc.findElementById(base) == null ? base : RootElements.nextId(doc, base);
    }

    private static Element element(BpmnDocument doc, String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return doc.findElementById(id);
    }

    private static Set<Element> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static List<Element> concat(List<Element> a, List<Element> b) {
        List<Element> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
