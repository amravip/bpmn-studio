package com.bpmnstudio.runtime.activitifamily;

import static com.bpmnstudio.runtime.activitifamily.FamilyXml.attr;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.kids;
import static com.bpmnstudio.runtime.activitifamily.FamilyXml.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnXml;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationCategory;
import com.bpmnstudio.core.validation.ValidationIssue;

/** Validation rules of the Activiti/Flowable family. Rule codes are {@code <preferredPrefix>.<rule>}. */
final class ActivitiFamilyValidators {

    static final String FOREIGN_RULE = "foreignNamespace";
    static final String MISSING_IMPL = "serviceTask.missingImplementation";
    static final String COMPACT_LOOP_RULE = "multiInstance.compactEndTag";
    static final String CONDITION_RULE = "condition.notExpression";

    /**
     * Activiti 9.0's MultiInstanceParser reads one event past {@code </multiInstanceLoopCharacteristics>}; when the
     * activity's end tag follows at once it is consumed, and everything after the activity is silently dropped
     * (verified against activiti-bpmn-converter 9.0.0; 5.22 and 6.0 and Flowable read the same XML fully).
     */
    private static void compactLoopCharacteristics(ActivitiDialect d, Element el, List<ValidationIssue> out) {
        if (d != ActivitiDialect.ACTIVITI || !"multiInstanceLoopCharacteristics".equals(el.getLocalName())
                || el.getNextSibling() != null || !(el.getParentNode() instanceof Element activity)) {
            return;
        }
        String owner = activity.getAttribute("id");
        out.add(ValidationIssue.warning(d.preferredPrefix() + "." + COMPACT_LOOP_RULE, ValidationCategory.RUNTIME,
                owner, "Activity '" + owner + "' ends right after its multi-instance settings. Activiti 9's parser"
                        + " then silently drops the rest of the process; a line break before the closing tag avoids it."));
    }

    private static final Pattern FQN = Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*$");
    private static final Set<String> EXPRESSION_ATTRS = Set.of("expression", "delegateExpression",
            "skipExpression", "sourceExpression", "targetExpression", "collection");
    private static final Set<String> LISTENERS = Set.of("executionListener", "taskListener");
    private static final Set<String> TASK_EVENTS = Set.of("create", "assignment", "complete", "delete");
    private static final Set<String> IMPL_ATTRS = Set.of("class", "delegateExpression", "expression", "type");

    private ActivitiFamilyValidators() {
    }

    /** All rules for one dialect, as one validator each so that a failing rule stays isolated. */
    static List<IBpmnValidator> all(ActivitiDialect d) {
        return List.of(
                doc -> rules(doc, d, "implementation"),
                doc -> rules(doc, d, "expressions"),
                doc -> rules(doc, d, "structure"),
                doc -> rules(doc, d, "dialect"));
    }

    /** Runs one group of rules; the group name keeps the four validators distinct. */
    private static List<ValidationIssue> rules(BpmnDocument doc, ActivitiDialect d, String group) {
        List<ValidationIssue> out = new ArrayList<>();
        for (Element el : doc.getAllElements()) {
            String ln = el.getLocalName();
            String id = el.getAttribute("id");
            switch (group) {
                case "implementation" -> {
                    if (ActivitiFamilySections.SERVICE_LIKE.contains(ln)) {
                        implementation(d, el, id, out);
                    }
                }
                case "expressions" -> {
                    expressions(d, el, id, out);
                    if ("sequenceFlow".equals(ln)) {
                        condition(d, el, id, out);
                    }
                }
                case "structure" -> structure(d, el, ln, id, out);
                case "dialect" -> {
                    dialect(d, el, id, out);
                    compactLoopCharacteristics(d, el, out);
                }
                default -> throw new IllegalArgumentException(group);
            }
        }
        if ("dialect".equals(group)) {
            foreignNamespace(doc, d, out);
        }
        return out;
    }

    private static void implementation(ActivitiDialect d, Element el, String id, List<ValidationIssue> out) {
        List<String> set = new ArrayList<>();
        for (String local : IMPL_ATTRS) {
            if (!FamilyXml.qAttr(el, d, local).isBlank()) {
                set.add(local);
            }
        }
        if (set.isEmpty() && el.getAttribute("implementation").isBlank() && "serviceTask".equals(el.getLocalName())) {
            out.add(ValidationIssue.warning(d.preferredPrefix() + "." + MISSING_IMPL, ValidationCategory.RUNTIME, id,
                    d.engineName() + " service task '" + id + "' has no " + d.preferredPrefix()
                            + ":class, :delegateExpression, :expression or :type attribute."));
        }
        if (set.size() > 1) {
            out.add(ValidationIssue.error(d.preferredPrefix() + ".implementation.multiple", ValidationCategory.RUNTIME,
                    id, "Task '" + id + "' sets more than one implementation (" + String.join(", ", set)
                            + "). Keep exactly one."));
        }
        if (el.hasAttributeNS(d.namespaceUri(), "expression") && FamilyXml.qAttr(el, d, "expression").isBlank()) {
            out.add(ValidationIssue.error(d.preferredPrefix() + ".expression.empty", ValidationCategory.RUNTIME, id,
                    "Task '" + id + "' has an empty expression. Enter ${...} or #{...}, or remove the expression."));
        }
        String cls = FamilyXml.qAttr(el, d, "class");
        if (!cls.isBlank()) {
            checkClass(d, cls, id, out);
        }
    }

    private static void expressions(ActivitiDialect d, Element el, String id, List<ValidationIssue> out) {
        NamedNodeMap attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            String local = a.getLocalName() == null ? a.getName() : a.getLocalName();
            if (!EXPRESSION_ATTRS.contains(local) || !isDialectOrPlain(a, d)) {
                continue;
            }
            String v = a.getValue().trim();
            if (v.isEmpty()) {
                continue;
            }
            if (!v.startsWith("${") && !v.startsWith("#{")) {
                out.add(ValidationIssue.warning(d.preferredPrefix() + ".expression.malformed", ValidationCategory.RUNTIME,
                        id, "Attribute '" + local + "' of '" + id + "' is not an expression: it must start with ${ or #{."));
            } else if (!balanced(v)) {
                out.add(ValidationIssue.error(d.preferredPrefix() + ".expression.unbalanced", ValidationCategory.RUNTIME,
                        id, "Attribute '" + local + "' of '" + id + "' has unbalanced braces: " + v));
            }
        }
    }

    /**
     * Condition of a sequence flow. Activiti and Flowable evaluate a condition only when it is written as an
     * expression, so plain text such as {@code amount > 100} is never true. A condition with a language attribute
     * is left alone, because its language decides how it is read.
     */
    private static void condition(ActivitiDialect d, Element flow, String id, List<ValidationIssue> out) {
        Element cond = BpmnXml.findChild(flow, "conditionExpression");
        String v = cond == null ? "" : cond.getTextContent().trim();
        if (v.isEmpty()) {
            return;
        }
        if ((v.contains("${") || v.contains("#{")) && !balanced(v)) {
            out.add(ValidationIssue.error(d.preferredPrefix() + ".expression.unbalanced", ValidationCategory.RUNTIME,
                    id, "Condition of sequence flow '" + id + "' has unbalanced braces: " + v));
            return;
        }
        if (!cond.getAttribute("language").isBlank() || wholeExpression(v)) {
            return;
        }
        out.add(ValidationIssue.warning(d.preferredPrefix() + "." + CONDITION_RULE, ValidationCategory.RUNTIME, id,
                "Condition '" + v + "' on sequence flow '" + id + "' is not an expression. Activiti and Flowable"
                        + " evaluate conditions as ${...}, so this one is never true. Use ${" + v + "}."));
    }

    /** True when the whole value is one expression: it starts with ${ or #{, ends with } and its braces balance. */
    static boolean wholeExpression(String v) {
        return (v.startsWith("${") || v.startsWith("#{")) && v.endsWith("}") && balanced(v);
    }

    private static void structure(ActivitiDialect d, Element el, String ln, String id, List<ValidationIssue> out) {
        if (LISTENERS.contains(ln) && el.getNamespaceURI() != null && d.namespaceUri().equals(el.getNamespaceURI())) {
            listener(d, el, ln, id, out);
        }
        if ("eventListener".equals(ln) && d.namespaceUri().equals(el.getNamespaceURI())) {
            String cls = attr(el, "class");
            if (!cls.isBlank()) {
                checkClass(d, cls, id, out);
            }
        }
        if ("mapException".equals(ln) && d.namespaceUri().equals(el.getNamespaceURI())) {
            String cls = text(el).trim();
            if (!cls.isBlank()) {
                checkClass(d, cls, id, out);
            }
        }
        if ("formProperty".equals(ln) && d.namespaceUri().equals(el.getNamespaceURI())) {
            if (attr(el, "id").isBlank()) {
                out.add(ValidationIssue.error(d.preferredPrefix() + ".formProperty.missingId", ValidationCategory.RUNTIME,
                        id, "A form property of '" + id + "' has no id."));
            }
            if ("enum".equals(attr(el, "type")) && kids(el, d, "value").isEmpty()) {
                out.add(ValidationIssue.error(d.preferredPrefix() + ".formProperty.enumWithoutValues",
                        ValidationCategory.RUNTIME, id, "Enum form property '" + attr(el, "id")
                        + "' has no values. Add at least one enum value."));
            }
        }
        if (("in".equals(ln) || "out".equals(ln)) && d.namespaceUri().equals(el.getNamespaceURI())) {
            if (attr(el, "target").isBlank() && attr(el, "targetExpression").isBlank()) {
                out.add(ValidationIssue.error(d.preferredPrefix() + ".callActivity.mapping.missingTarget",
                        ValidationCategory.RUNTIME, id, "A call activity '" + ln + "' mapping has no target."));
            }
            if (!attr(el, "source").isBlank() && !attr(el, "sourceExpression").isBlank()) {
                out.add(ValidationIssue.error(d.preferredPrefix() + ".callActivity.mapping.ambiguousSource",
                        ValidationCategory.RUNTIME, id, "A call activity '" + ln + "' mapping sets both source and "
                        + "sourceExpression. Keep one."));
            }
        }
        if ("multiInstanceLoopCharacteristics".equals(ln)) {
            String elementVar = FamilyXml.qAttr(el, d, "elementVariable");
            String indexVar = FamilyXml.qAttr(el, d, "elementIndexVariable");
            if ((!elementVar.isBlank() || !indexVar.isBlank()) && FamilyXml.qAttr(el, d, "collection").isBlank()) {
                out.add(ValidationIssue.warning(d.preferredPrefix() + ".multiInstance.elementVariableWithoutCollection",
                        ValidationCategory.RUNTIME, id, "Multi-instance activity '" + id
                        + "' sets an element variable but no collection."));
            }
        }
    }

    private static void listener(ActivitiDialect d, Element el, String ln, String id, List<ValidationIssue> out) {
        Element owner = el.getParentNode() != null && el.getParentNode().getParentNode() instanceof Element o
                ? o : null;
        String ownerLn = owner == null ? "" : owner.getLocalName();
        // Listeners carry no id of their own: report them on the element they belong to.
        if (id.isBlank() && owner != null) {
            id = owner.getAttribute("id");
        }
        String event = attr(el, "event");
        String type = attr(el, "type");
        boolean hasScript = !kids(el, d, "script").isEmpty();
        boolean hasImpl = !attr(el, "class").isBlank() || !attr(el, "expression").isBlank()
                || !attr(el, "delegateExpression").isBlank() || ("script".equals(type) && hasScript);
        if (!hasImpl) {
            out.add(ValidationIssue.error(d.preferredPrefix() + ".listener.missingImplementation",
                    ValidationCategory.RUNTIME, id, ln + " of '" + ownerLn + "' has no class, expression, delegate"
                    + " expression or script."));
        }
        boolean validEvent;
        if ("taskListener".equals(ln)) {
            validEvent = "userTask".equals(ownerLn) && TASK_EVENTS.contains(event);
        } else if ("sequenceFlow".equals(ownerLn)) {
            validEvent = "take".equals(event);
        } else {
            validEvent = "start".equals(event) || "end".equals(event);
        }
        if (!validEvent && "sequenceFlow".equals(ownerLn) && !"taskListener".equals(ln)) {
            // Activiti 5 ignores the event of a sequence-flow listener and runs it on every take; Activiti 6+ and
            // Flowable only run listeners whose event is "take". Files from Activiti 5 systems often say "start".
            out.add(ValidationIssue.warning(d.preferredPrefix() + ".listener.sequenceFlowEvent",
                    ValidationCategory.RUNTIME, id, "Listener on sequence flow '" + id + "' has event '" + event
                            + "'. Activiti 5 runs it whenever the flow is taken, but Activiti 6+ and Flowable run"
                            + " sequence-flow listeners only for event 'take', so it never runs there. Use 'take'."));
        } else if (!validEvent) {
            out.add(ValidationIssue.error(d.preferredPrefix() + ".listener.invalidEvent", ValidationCategory.RUNTIME,
                    id, "Listener event '" + event + "' is not valid for " + ownerLn + " '" + id + "'."));
        }
        String cls = attr(el, "class");
        if (!cls.isBlank()) {
            checkClass(d, cls, id, out);
        }
    }

    private static void dialect(ActivitiDialect d, Element el, String id, List<ValidationIssue> out) {
        if (d.flowable()) {
            return;
        }
        NamedNodeMap attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            if (d.namespaceUri().equals(a.getNamespaceURI()) && ActivitiFamilySections.FLOWABLE_ONLY_ATTRS.contains(a.getLocalName())) {
                out.add(ValidationIssue.warning(d.preferredPrefix() + ".flowableOnly", ValidationCategory.RUNTIME, id,
                        "Attribute '" + a.getLocalName() + "' is only supported by Flowable."));
            }
        }
    }

    private static void foreignNamespace(BpmnDocument doc, ActivitiDialect d, List<ValidationIssue> out) {
        ActivitiDialect other = d.other();
        for (Element el : doc.getAllElements()) {
            boolean foreign = other.namespaceUri().equals(el.getNamespaceURI());
            NamedNodeMap attrs = el.getAttributes();
            for (int i = 0; i < attrs.getLength() && !foreign; i++) {
                foreign = other.namespaceUri().equals(((Attr) attrs.item(i)).getNamespaceURI());
            }
            if (foreign) {
                String root = doc.getDefinitionsElement().getAttribute("id");
                out.add(ValidationIssue.warning(d.preferredPrefix() + "." + FOREIGN_RULE, ValidationCategory.RUNTIME,
                        root, "The document uses " + other.engineName() + " extensions (" + other.preferredPrefix()
                        + ":) while " + d.engineName() + " is active. Convert them to " + d.preferredPrefix() + ":."));
                return;
            }
        }
    }

    private static boolean isDialectOrPlain(Attr a, ActivitiDialect d) {
        String ns = a.getNamespaceURI();
        return ns == null || d.namespaceUri().equals(ns);
    }

    private static void checkClass(ActivitiDialect d, String cls, String id, List<ValidationIssue> out) {
        String v = cls.trim();
        if (v.startsWith("${") || v.startsWith("#{")) {
            return;
        }
        if (!FQN.matcher(v).matches()) {
            out.add(ValidationIssue.warning(d.preferredPrefix() + ".className.invalid", ValidationCategory.RUNTIME, id,
                    "'" + v + "' is not a valid Java class name (on '" + id + "')."));
        }
    }

    /** True when every ${ / #{ opener is closed by a matching brace and no stray brace follows. */
    static boolean balanced(String v) {
        int depth = 0;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (depth == 0) {
                if ((c == '$' || c == '#') && i + 1 < v.length() && v.charAt(i + 1) == '{') {
                    depth = 1;
                    i++;
                } else if (c == '}') {
                    return false;
                }
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
            }
        }
        return depth == 0;
    }
}
