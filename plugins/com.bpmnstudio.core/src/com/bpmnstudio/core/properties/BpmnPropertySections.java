package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.CompositeCommand;
import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.PropertyField.ActionField;
import com.bpmnstudio.core.properties.PropertyField.BooleanField;
import com.bpmnstudio.core.properties.PropertyField.ChoiceField;
import com.bpmnstudio.core.properties.PropertyField.Feedback;
import com.bpmnstudio.core.properties.PropertyField.ReferenceField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertyField.TextHints;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Builds UI-independent property sections for a BPMN element from the live DOM.
 *
 * <p>Attribute rules: a value equal to the BPMN default is removed from the element rather than
 * written (cancelActivity=true, isInterrupting=true, testBefore=false, isSequential=false,
 * isForCompensation=false, instantiate=false, isClosed=false, processType=None,
 * gatewayDirection=Unspecified, eventGatewayType=Exclusive). The exception is {@code isExecutable},
 * which has no default in the XSD and is always written explicitly.
 *
 * <p>Nothing in this class caches an element. Every getter and setter resolves the element by id when
 * it runs, so the sections stay valid after undo/redo or a source-view replacement.
 */
public final class BpmnPropertySections {

    private static final String TIMER_DEF = "timerEventDefinition";
    private static final List<String> TIMER_TYPES = List.of("timeDate", "timeDuration", "timeCycle");
    private static final List<String> LOOP_TYPES = List.of("none", "standard", "parallel", "sequential");
    private static final String STANDARD_LOOP = "standardLoopCharacteristics";
    private static final String MULTI_LOOP = "multiInstanceLoopCharacteristics";
    private static final String CONDITION_LANGUAGE_TIP = "Language of the condition expression, written as the language"
            + " attribute. Blank uses the engine default (JUEL for Activiti and Flowable, MVEL for jBPM). Ctrl+Space"
            + " lists the languages the active engine offers. Example: `groovy`.";

    private static final List<Choice> TIMER_CHOICES = List.of(
            new Choice("timeDate", "Date"), new Choice("timeDuration", "Duration"), new Choice("timeCycle", "Cycle"));
    private static final List<Choice> LOOP_CHOICES = List.of(
            new Choice("none", "None"), new Choice("standard", "Standard loop"),
            new Choice("parallel", "Parallel multi-instance"), new Choice("sequential", "Sequential multi-instance"));
    private static final List<Choice> DIRECTION_CHOICES = List.of(
            new Choice("Unspecified", "Unspecified"), new Choice("Converging", "Converging"),
            new Choice("Diverging", "Diverging"), new Choice("Mixed", "Mixed"));
    private static final List<Choice> EVENT_GATEWAY_CHOICES = List.of(
            new Choice("Exclusive", "Exclusive"), new Choice("Parallel", "Parallel"));
    private static final List<Choice> PROCESS_TYPE_CHOICES = List.of(
            new Choice("None", "None"), new Choice("Public", "Public"), new Choice("Private", "Private"));

    private BpmnPropertySections() {
    }

    /**
     * Sections for the element with the given id. A null or blank id selects the first process, or the
     * definitions element when there is none. Process and definitions selections also get the global
     * Messages, Signals, Errors and Escalations sections. Unknown ids yield an empty list.
     */
    public static List<PropertySection> forElement(BpmnDocument doc, String elementId) {
        return forElement(doc, elementId, List.of());
    }

    /**
     * As {@link #forElement(BpmnDocument, String)}, with the condition languages an engine knows. They are offered on
     * Ctrl+Space in the "Condition language" fields; any other language can still be typed.
     */
    public static List<PropertySection> forElement(BpmnDocument doc, String elementId, List<String> conditionLanguages) {
        Objects.requireNonNull(doc, "doc");
        List<String> languages = conditionLanguages == null ? List.of() : List.copyOf(conditionLanguages);
        Element target = resolve(doc, elementId);
        if (target == null || !BpmnNamespaces.BPMN2.equals(target.getNamespaceURI())) {
            return List.of();
        }
        String ln = target.getLocalName();
        String id = target.getAttribute("id");
        List<PropertySection> out = new ArrayList<>();
        if ("definitions".equals(ln)) {
            out.addAll(globalSections(doc));
        } else if ("process".equals(ln)) {
            out.add(processSection(doc, id));
            out.addAll(globalSections(doc));
        } else if ("sequenceFlow".equals(ln)) {
            out.addAll(sequenceFlowSections(doc, target, languages));
        } else if (BpmnXml.GATEWAY_TYPES.contains(ln)) {
            out.addAll(gatewaySections(doc, target, languages));
        } else if (BpmnXml.CATCH_EVENT_TYPES.contains(ln) || BpmnXml.THROW_EVENT_TYPES.contains(ln)) {
            out.addAll(eventSections(doc, target, languages));
        } else if (BpmnXml.ACTIVITY_TYPES.contains(ln)) {
            out.addAll(activitySections(doc, target));
        }
        return List.copyOf(out);
    }

    /**
     * Plain (no-namespace) attribute local names that the core sections can edit directly on an element of this
     * BPMN type. Runtime descriptors for the same attributes are redundant and the UI hides them. The set depends
     * only on the element type, so it may name an attribute that a section shows only in some contexts (such as
     * {@code isInterrupting} on a start event, which is shown inside event sub-processes only).
     */
    public static Set<String> editedAttributes(String elementLocalName) {
        String ln = Objects.requireNonNull(elementLocalName, "elementLocalName");
        Set<String> out = new HashSet<>();
        if ("process".equals(ln)) {
            out.addAll(List.of("isExecutable", "processType", "isClosed"));
        }
        if (BpmnXml.GATEWAY_TYPES.contains(ln)) {
            out.add("gatewayDirection");
        }
        if (BpmnXml.DEFAULT_GATEWAY_TYPES.contains(ln)) {
            out.add("default");
        }
        if ("eventBasedGateway".equals(ln)) {
            out.addAll(List.of("instantiate", "eventGatewayType"));
        }
        if ("boundaryEvent".equals(ln)) {
            out.addAll(List.of("cancelActivity", "attachedToRef"));
        }
        if ("startEvent".equals(ln)) {
            out.add("isInterrupting");
        }
        if (BpmnXml.ACTIVITY_TYPES.contains(ln)) {
            out.add("isForCompensation");
        }
        if ("scriptTask".equals(ln)) {
            out.add("scriptFormat");
        }
        if ("callActivity".equals(ln)) {
            out.add("calledElement");
        }
        if (List.of("serviceTask", "sendTask", "receiveTask", "businessRuleTask").contains(ln)) {
            out.add("implementation");
        }
        if ("sendTask".equals(ln) || "receiveTask".equals(ln)) {
            out.add("messageRef");
        }
        if ("receiveTask".equals(ln)) {
            out.add("instantiate");
        }
        return Set.copyOf(out);
    }

    // ================================================================ process and globals

    private static PropertySection processSection(BpmnDocument doc, String pid) {
        List<PropertyField> f = List.of(
                boolAttrField(doc, "Executable",
                        "Whether an engine should run this process (written as isExecutable). The XSD has no default,"
                                + " so the value is always written. Engines skip processes that are not executable.",
                        pid, "isExecutable", false, null),
                choiceAttrField(doc, "Process type",
                        "Public processes take part in a collaboration with other participants, private processes"
                                + " are internal. None leaves the attribute unset. Example: `Private`.",
                        pid, "processType", "None", PROCESS_TYPE_CHOICES),
                boolAttrField(doc, "Closed",
                        "A closed process does not communicate with other processes, so it has no message flows."
                                + " Written as isClosed; the default is off.",
                        pid, "isClosed", false, Boolean.FALSE));
        return new PropertySection("process", "Process", f);
    }

    private static List<PropertySection> globalSections(BpmnDocument doc) {
        return List.of(
                rootSection(doc, "messages", "Messages", ReferenceKind.MESSAGE, null, "messageRef"),
                rootSection(doc, "signals", "Signals", ReferenceKind.SIGNAL, null, "signalRef"),
                rootSection(doc, "errors", "Errors", ReferenceKind.ERROR, "errorCode", "errorRef"),
                rootSection(doc, "escalations", "Escalations", ReferenceKind.ESCALATION, "escalationCode",
                        "escalationRef"));
    }

    private static PropertySection rootSection(BpmnDocument doc, String sectionId, String title,
                                               ReferenceKind kind, String codeAttr, String refAttr) {
        List<PropertyField> fields = new ArrayList<>();
        for (Element item : RootElements.rootElements(doc, kind.elementName())) {
            String itemId = item.getAttribute("id");
            if (itemId.isBlank()) {
                continue;
            }
            fields.add(textAttrField(doc, "Name (" + itemId + ")",
                    "Display name of this " + kind.elementName() + ", shown in lists and in the properties of the"
                            + " events that use it. Example: `Order rejected`.",
                    false, itemId, "name"));
            if (codeAttr != null) {
                String codeLabel = "errorCode".equals(codeAttr) ? "Error code" : "Escalation code";
                fields.add(textAttrField(doc, codeLabel + " (" + itemId + ")",
                        "Code that a throwing event sends and that a catching event matches. Use a short, stable code"
                                + " without spaces. Example: `ORDER_REJECTED`.",
                        false, itemId, codeAttr));
            }
            List<String> refs = RootElements.referencedBy(doc, itemId);
            boolean removable = refs.isEmpty();
            fields.add(new ActionField("Remove",
                    removable ? "Remove " + itemId : "Referenced by " + String.join(", ", refs),
                    removable, () -> new RemoveRootElementCommand(doc, itemId)));
        }
        fields.add(new ActionField("Add " + kind.elementName(), "Create a new global " + kind.elementName() + ".",
                true, () -> new AddRootElementCommand(doc, kind.elementName(),
                        RootElements.nextId(doc, kind.idPrefix()), null, Map.of())));
        return new PropertySection(sectionId, title, fields);
    }

    // ================================================================ sequence flow and gateways

    private static List<PropertySection> sequenceFlowSections(BpmnDocument doc, Element flow, List<String> languages) {
        String fid = flow.getAttribute("id");
        String src = flow.getAttribute("sourceRef");
        List<PropertyField> f = new ArrayList<>();
        f.add(withHints(exprField(doc, "Condition",
                        "Condition that must be true for a token to take this flow. Use a boolean expression over the"
                                + " process variables; leave it blank for an unconditional flow. Example: `${amount > 1000}`.",
                        true, fid, "conditionExpression"),
                TextHints.expression(0, ExpressionFeedback::braces)));
        f.add(withHints(exprLangField(doc, "Condition language", CONDITION_LANGUAGE_TIP, fid, "conditionExpression"),
                TextHints.NONE.withSuggestions(languages)));
        Element source = doc.findElementById(src);
        if (source != null && (BpmnXml.DEFAULT_GATEWAY_TYPES.contains(source.getLocalName())
                || BpmnXml.ACTIVITY_TYPES.contains(source.getLocalName()))) {
            Supplier<Boolean> isDefault = () -> {
                Element s = doc.findElementById(src);
                return s != null && fid.equals(s.getAttribute("default"));
            };
            Function<Boolean, ICommand> setter = v -> {
                if (v == null || v.equals(isDefault.get())) {
                    return null;
                }
                return new ElementEditCommand(doc, "Set default flow", src, el -> {
                    if (v) {
                        el.setAttribute("default", fid);
                    } else if (fid.equals(el.getAttribute("default"))) {
                        el.removeAttribute("default");
                    }
                });
            };
            f.add(new BooleanField("Is default flow",
                    "The source " + source.getLocalName() + " takes this flow when no condition matches.",
                    isDefault, setter));
        }
        return List.of(new PropertySection("sequenceFlow", "Sequence flow", f));
    }

    private static List<PropertySection> gatewaySections(BpmnDocument doc, Element gw, List<String> languages) {
        String id = gw.getAttribute("id");
        String ln = gw.getLocalName();
        List<PropertyField> f = new ArrayList<>();
        f.add(choiceAttrField(doc, "Gateway direction",
                "Modelling hint for how the gateway splits or merges flows: Diverging (one in, many out), Converging"
                        + " (many in, one out) or Mixed. Unspecified leaves it to the engine. Engines do not use it to run"
                        + " the process.",
                id, "gatewayDirection", "Unspecified", DIRECTION_CHOICES));
        if (BpmnXml.DEFAULT_GATEWAY_TYPES.contains(ln)) {
            List<Choice> choices = new ArrayList<>();
            choices.add(new Choice("", "(none)"));
            for (Element flow : outgoingFlows(doc, id)) {
                String fid = flow.getAttribute("id");
                choices.add(new Choice(fid, "To " + targetLabel(doc, flow) + " (" + flowName(flow) + ")"));
            }
            f.add(choiceAttrField(doc, "Default flow",
                    "Outgoing flow that is taken when no other condition is true. Choose one of the flows that leave"
                            + " this gateway, or (none) to have no default. Set a default when a token may match no"
                            + " condition.",
                    id, "default", "", choices));
        }
        if ("complexGateway".equals(ln)) {
            f.add(withHints(exprField(doc, "Activation condition",
                            "Expression evaluated when tokens arrive on the incoming flows. The gateway passes tokens on"
                                    + " while it is true. Example: `${approvals >= 2}`.",
                            true, id, "activationCondition"),
                    TextHints.expression(2, ExpressionFeedback::braces)));
        }
        if ("eventBasedGateway".equals(ln)) {
            f.add(boolAttrField(doc, "Instantiate",
                    "When ticked, the event based gateway can start a new process instance: the first event that"
                            + " arrives creates the instance. Use it only at the start of a process. Written as"
                            + " instantiate; the default is off.",
                    id, "instantiate", false, Boolean.FALSE));
            f.add(choiceAttrField(doc, "Event gateway type",
                    "Exclusive (default): the first event that occurs selects the path and the other events are"
                            + " discarded. Parallel: the gateway waits for all of its events, like a join.",
                    id, "eventGatewayType", "Exclusive", EVENT_GATEWAY_CHOICES));
        }
        List<PropertySection> out = new ArrayList<>();
        out.add(new PropertySection("gateway", "Gateway", f));
        if (BpmnXml.DEFAULT_GATEWAY_TYPES.contains(ln)) {
            PropertySection branches = branchSection(doc, id);
            if (!branches.fields().isEmpty()) {
                out.add(branches);
            }
        }
        return out;
    }

    /**
     * One condition field per outgoing flow, in document order. The fields edit the flow's conditionExpression
     * through the same setter as the sequence flow section, so undo behaves the same way.
     */
    private static PropertySection branchSection(BpmnDocument doc, String gatewayId) {
        List<PropertyField> fields = new ArrayList<>();
        for (Element flow : outgoingFlows(doc, gatewayId)) {
            String fid = flow.getAttribute("id");
            String name = flow.getAttribute("name");
            String flowRef = name.isBlank() ? fid : "flow '" + name + "' (" + fid + ")";
            String tooltip = "Condition for " + flowRef + " to " + targetLabel(doc, flow)
                    + ". The gateway takes the first flow whose condition is true. Give every flow a condition except the"
                    + " default flow. Example: `${amount > 1000}`.";
            Supplier<String> get = childTextGetter(doc, fid, "conditionExpression");
            fields.add(new TextField("To " + targetLabel(doc, flow), tooltip, true, get,
                    exprTextSetter(doc, fid, "conditionExpression", get),
                    TextHints.expression(2, text -> branchFeedback(doc, gatewayId, fid, text))));
        }
        return new PropertySection("branches", "Branches", fields);
    }

    /** Live check of one branch condition: the default flow rules first, then a missing condition. */
    private static Feedback branchFeedback(BpmnDocument doc, String gatewayId, String flowId, String text) {
        Feedback braces = ExpressionFeedback.braces(text);
        if (braces != null) {
            return braces;
        }
        Element gw = doc.findElementById(gatewayId);
        if (gw == null) {
            return null;
        }
        boolean hasCondition = text != null && !text.isBlank();
        if (flowId.equals(gw.getAttribute("default"))) {
            return hasCondition
                    ? new Feedback(Feedback.Level.WARNING, "The engine ignores the condition on the default flow.")
                    : new Feedback(Feedback.Level.INFO, "Default flow: taken when no other condition is true.");
        }
        if (!hasCondition && outgoingFlows(doc, gatewayId).size() > 1) {
            return new Feedback(Feedback.Level.WARNING, "No condition. Add one, or make this the default flow.");
        }
        return null;
    }

    /** Target element name, or its id when unnamed (or the id alone when the target is missing). */
    private static String targetLabel(BpmnDocument doc, Element flow) {
        String targetId = flow.getAttribute("targetRef");
        Element target = targetId.isBlank() ? null : doc.findElementById(targetId);
        String name = target == null ? "" : target.getAttribute("name");
        return name.isBlank() ? targetId : name;
    }

    /** Flow name, or its id when unnamed. */
    private static String flowName(Element flow) {
        String name = flow.getAttribute("name");
        return name.isBlank() ? flow.getAttribute("id") : name;
    }

    private static List<Element> outgoingFlows(BpmnDocument doc, String gatewayId) {
        List<Element> out = new ArrayList<>();
        for (Element el : doc.getElementsByBpmnLocalName("sequenceFlow")) {
            if (gatewayId.equals(el.getAttribute("sourceRef"))) {
                out.add(el);
            }
        }
        return out;
    }

    // ================================================================ events

    private static List<PropertySection> eventSections(BpmnDocument doc, Element ev, List<String> languages) {
        String id = ev.getAttribute("id");
        List<PropertySection> out = new ArrayList<>();
        boolean catchesErrors = "boundaryEvent".equals(ev.getLocalName()) || isEventSubProcessStart(ev);
        for (Element def : BpmnXml.bpmnChildren(ev)) {
            String dl = def.getLocalName();
            if (dl == null || !dl.endsWith("EventDefinition")) {
                continue;
            }
            switch (dl) {
                case TIMER_DEF -> out.add(timerSection(doc, id));
                case "messageEventDefinition" -> out.add(new PropertySection("message", "Message event", List.of(
                        refField(doc, "Message",
                                "Message that this event sends or waits for. Pick one of the messages defined in the"
                                        + " Messages section of this document. Example: `Msg_OrderShipped`.",
                                ReferenceKind.MESSAGE, id, "messageRef", "messageEventDefinition"))));
                case "signalEventDefinition" -> out.add(new PropertySection("signal", "Signal event", List.of(
                        refField(doc, "Signal",
                                "Signal that this event throws or catches. Pick one of the signals defined in the"
                                        + " Signals section. Example: `Sig_PriceChanged`.",
                                ReferenceKind.SIGNAL, id, "signalRef", "signalEventDefinition"))));
                case "errorEventDefinition" -> {
                    ReferenceField errorRef = refField(doc, "Error",
                            "Error that this event throws or catches. Error codes are edited in the global Errors"
                                    + " section. Example: `Err_OrderRejected`.",
                            ReferenceKind.ERROR, id, "errorRef", "errorEventDefinition");
                    out.add(new PropertySection("error", "Error event", List.of(
                            catchesErrors ? catchAnyErrorField(errorRef) : errorRef)));
                }
                case "escalationEventDefinition" -> out.add(new PropertySection("escalation", "Escalation event",
                        List.of(refField(doc, "Escalation",
                                "Escalation that this event throws or catches. Escalation codes are edited in the"
                                        + " global Escalations section. Example: `Esc_SlaBreached`.",
                                ReferenceKind.ESCALATION, id, "escalationRef", "escalationEventDefinition"))));
                case "conditionalEventDefinition" -> out.add(new PropertySection("conditional", "Conditional event",
                        List.of(withHints(exprField(doc, "Condition",
                                        "Condition that starts this conditional event: the event fires when the"
                                                + " expression becomes true. Use a boolean expression over the process"
                                                + " variables. Example: `${order.total > 1000}`.",
                                        true, id, "condition", "conditionalEventDefinition"),
                                TextHints.expression(2, ExpressionFeedback::braces)),
                                withHints(exprLangField(doc, "Condition language", CONDITION_LANGUAGE_TIP, id,
                                        "condition", "conditionalEventDefinition"),
                                        TextHints.NONE.withSuggestions(languages)))));
                case "linkEventDefinition" -> out.add(new PropertySection("link", "Link event", List.of(
                        textAttrField(doc, "Link name",
                                "Name shared by a link throw event and its link catch event. A pair of link events"
                                        + " connects two places of the same process without a sequence flow. Example:"
                                        + " `ToPayment`.",
                                false, id, "name", "linkEventDefinition"))));
                default -> {
                    // Cancel, compensate, terminate: no editable properties.
                }
            }
        }
        if (BpmnXml.CATCH_EVENT_TYPES.contains(ev.getLocalName())) {
            if ("boundaryEvent".equals(ev.getLocalName())) {
                out.add(new PropertySection("boundary", "Boundary event", List.of(
                        boolAttrField(doc, "Interrupting",
                                "When the event fires, the attached activity is cancelled (default). Clear it for a"
                                        + " non-interrupting event, which starts a parallel path and leaves the activity"
                                        + " running. Written as cancelActivity.",
                                id, "cancelActivity", true, Boolean.TRUE),
                        attachedToField(doc, id))));
            }
            if (isEventSubProcessStart(ev)) {
                out.add(new PropertySection("start", "Start event", List.of(
                        boolAttrField(doc, "Is interrupting",
                                "When the event fires, the enclosing scope is cancelled (default). Clear it for a"
                                        + " non-interrupting event subprocess, which runs alongside the main flow."
                                        + " Written as isInterrupting.",
                                id, "isInterrupting", true, Boolean.TRUE))));
            }
        }
        return out;
    }

    private static boolean isEventSubProcessStart(Element ev) {
        if (!"startEvent".equals(ev.getLocalName())) {
            return false;
        }
        return ev.getParentNode() instanceof Element p && "subProcess".equals(p.getLocalName())
                && "true".equals(p.getAttribute("triggeredByEvent").trim());
    }

    private static PropertySection timerSection(BpmnDocument doc, String id) {
        Supplier<String> type = () -> {
            Element def = walk(doc.findElementById(id), TIMER_DEF);
            if (def == null) {
                return "";
            }
            for (String t : TIMER_TYPES) {
                if (BpmnXml.findChild(def, t) != null) {
                    return t;
                }
            }
            return "";
        };
        Supplier<String> text = () -> {
            Element def = walk(doc.findElementById(id), TIMER_DEF);
            Element c = firstTimerChild(def);
            return c == null ? "" : c.getTextContent();
        };
        List<PropertyField> f = List.of(
                new ChoiceField("Type",
                        "How the timer fires: Date (one fixed point in time), Duration (once, after a delay) or Cycle"
                                + " (repeats). Switching the type replaces the timer value. Example: Duration for a"
                                + " reminder two days after a task starts.",
                        TIMER_CHOICES, type, timerTypeSetter(doc, id, type)),
                new TextField("Expression",
                        "The timer value for the chosen type: an ISO-8601 timestamp for Date, an ISO-8601 duration for"
                                + " Duration, and an ISO-8601 repeating interval or a cron expression for Cycle. An"
                                + " expression is also accepted. Example: `PT5M` (duration), `2027-01-15T09:00:00`"
                                + " (date), `R3/PT10H` (cycle) or `${dueDate}` (expression).",
                        false, text, timerTextSetter(doc, id, text),
                        TextHints.expression(0, v -> TimerExpressions.check(type.get(), v))));
        return new PropertySection("timer", "Timer event", f);
    }

    private static Element firstTimerChild(Element def) {
        if (def == null) {
            return null;
        }
        for (String t : TIMER_TYPES) {
            Element c = BpmnXml.findChild(def, t);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    private static Function<String, ICommand> timerTypeSetter(BpmnDocument doc, String id, Supplier<String> get) {
        return v -> {
            if (v == null || v.equals(get.get()) || !TIMER_TYPES.contains(v)) {
                return null;
            }
            return new ElementEditCommand(doc, "Set timer type", id, el -> {
                Element def = BpmnXml.findChild(el, TIMER_DEF);
                if (def == null) {
                    return;
                }
                Element existing = firstTimerChild(def);
                String text = existing == null ? "" : existing.getTextContent();
                String lang = existing == null ? null : existing.getAttribute("language");
                for (String t : TIMER_TYPES) {
                    BpmnXml.removeChildren(def, t);
                }
                BpmnXml.writeExpression(def, v, text, lang);
            });
        };
    }

    private static Function<String, ICommand> timerTextSetter(BpmnDocument doc, String id, Supplier<String> get) {
        return v -> {
            String value = v == null ? "" : v;
            if (value.equals(get.get())) {
                return null;
            }
            return new ElementEditCommand(doc, "Set timer value", id, el -> {
                Element def = BpmnXml.findChild(el, TIMER_DEF);
                if (def == null) {
                    return;
                }
                Element existing = firstTimerChild(def);
                String type = existing == null ? "timeDate" : existing.getLocalName();
                String lang = existing == null ? null : existing.getAttribute("language");
                BpmnXml.setExpression(def, type, value, lang);
            });
        };
    }

    // ================================================================ activities

    private static List<PropertySection> activitySections(BpmnDocument doc, Element act) {
        String id = act.getAttribute("id");
        String ln = act.getLocalName();
        List<PropertySection> out = new ArrayList<>();

        String loop = loopType(act);
        List<PropertyField> loopFields = new ArrayList<>();
        loopFields.add(new ChoiceField("Loop type",
                "None: the activity runs once. Standard loop: repeats while the loop condition holds. Parallel or"
                        + " sequential multi-instance: runs once per item of a collection or per cardinality, all at once"
                        + " or one after another. Example: Sequential for items that must be handled in order.",
                LOOP_CHOICES, loopTypeGetter(doc, id), loopTypeSetter(doc, id, loopTypeGetter(doc, id))));
        if ("standard".equals(loop)) {
            loopFields.add(withHints(exprField(doc, "Loop condition",
                            "Expression checked for each iteration of a standard loop. The loop repeats while it is true."
                                    + " Test before decides whether it is checked before the first run. Example:"
                                    + " `${counter < 3}`.",
                            false, id, "loopCondition", STANDARD_LOOP),
                    TextHints.expression(0, ExpressionFeedback::braces)));
            loopFields.add(boolAttrField(doc, "Test before",
                    "When ticked, the loop condition is checked before the first iteration (the activity may run zero"
                            + " times). When cleared, the activity runs once before the first check. Written as"
                            + " testBefore; the default is off.",
                    id, "testBefore", false, Boolean.FALSE, STANDARD_LOOP));
            loopFields.add(withHints(textAttrField(doc, "Loop maximum",
                            "Upper limit on the iterations of a standard loop, as a whole number. Use it as a safety stop"
                                    + " even when the loop condition should end the loop. Example: `10`.",
                            false, id, "loopMaximum", STANDARD_LOOP),
                    new TextHints(0, false, ExpressionFeedback::wholeNumber)));
        } else if ("parallel".equals(loop) || "sequential".equals(loop)) {
            loopFields.add(withHints(exprField(doc, "Loop cardinality",
                            "Number of instances when there is no collection: a whole number or an expression that yields"
                                    + " one. Example: `3` or `${numberOfItems}`.",
                            false, id, "loopCardinality", MULTI_LOOP),
                    TextHints.expression(0, ExpressionFeedback::wholeNumberOrExpression)));
            loopFields.add(withHints(exprField(doc, "Completion condition",
                            "Expression checked after each instance completes. When it is true the remaining instances are"
                                    + " cancelled, for example when one approval is enough. Example: `${approved == true}`.",
                            false, id, "completionCondition", MULTI_LOOP),
                    TextHints.expression(0, ExpressionFeedback::braces)));
        }
        out.add(new PropertySection("loop", "Loop", loopFields));

        out.add(new PropertySection("activity", "Activity", List.of(
                boolAttrField(doc, "For compensation",
                        "When ticked, the activity is a compensation handler: it runs only to undo a completed activity"
                                + " when a compensation event is thrown. Written as isForCompensation; the default is off."
                                + " Leave it off for normal activities.",
                        id, "isForCompensation", false, Boolean.FALSE))));

        if ("scriptTask".equals(ln)) {
            Supplier<String> script = childTextGetter(doc, id, "script");
            out.add(new PropertySection("script", "Script", List.of(
                    textAttrField(doc, "Script format",
                            "Language of the script body, for example `groovy` or `javascript`. The engine needs a matching"
                                    + " script engine on its classpath. Example: `groovy`.",
                            false, id, "scriptFormat"),
                    new TextField("Script",
                            "The code that the task runs, written in the script format above. Long scripts are stored in"
                                    + " CDATA, so characters such as < need no escaping. Example: `execution.setVariable"
                                    + "(\"total\", 42);`.",
                            true, script, childTextSetter(doc, id, "script", script),
                            new TextHints(10, true, null)))));
        }
        if ("callActivity".equals(ln)) {
            out.add(new PropertySection("callActivity", "Call activity", List.of(
                    refField(doc, "Called element",
                            "Process that this call activity starts, by id. The list shows the processes of this document."
                                    + " Example: `Process_Payment`.",
                            ReferenceKind.PROCESS, id, "calledElement"))));
        }

        List<PropertyField> task = new ArrayList<>();
        if (List.of("serviceTask", "sendTask", "receiveTask", "businessRuleTask").contains(ln)) {
            task.add(textAttrField(doc, "Implementation (BPMN)",
                    "Standard BPMN implementation attribute, for example `##WebService` or `##unspecified`. Activiti and"
                            + " Flowable read the Implementation section of the engine instead, so set the implementation"
                            + " there. Example: `##WebService`.",
                    false, id, "implementation"));
        }
        if ("sendTask".equals(ln) || "receiveTask".equals(ln)) {
            task.add(refField(doc, "Message",
                    "Message that this send or receive task uses. Pick one of the messages defined in the Messages section."
                            + " Example: `Msg_OrderShipped`.",
                    ReferenceKind.MESSAGE, id, "messageRef"));
        }
        if ("receiveTask".equals(ln)) {
            task.add(boolAttrField(doc, "Instantiate",
                    "When ticked, the receive task can start a new process instance when its message arrives. Use it only"
                            + " for the first task of a process. Written as instantiate; the default is off.",
                    id, "instantiate", false, Boolean.FALSE));
        }
        if (!task.isEmpty()) {
            out.add(new PropertySection("task", "Task", task));
        }
        return out;
    }

    private static String loopType(Element act) {
        if (act == null) {
            return "none";
        }
        if (BpmnXml.findChild(act, STANDARD_LOOP) != null) {
            return "standard";
        }
        Element mi = BpmnXml.findChild(act, MULTI_LOOP);
        if (mi != null) {
            return "true".equals(mi.getAttribute("isSequential").trim()) ? "sequential" : "parallel";
        }
        return "none";
    }

    private static Supplier<String> loopTypeGetter(BpmnDocument doc, String id) {
        return () -> loopType(doc.findElementById(id));
    }

    private static Function<String, ICommand> loopTypeSetter(BpmnDocument doc, String id, Supplier<String> get) {
        return v -> {
            if (v == null || v.equals(get.get()) || !LOOP_TYPES.contains(v)) {
                return null;
            }
            return new ElementEditCommand(doc, "Set loop type", id, el -> {
                BpmnXml.removeChildren(el, STANDARD_LOOP);
                BpmnXml.removeChildren(el, MULTI_LOOP);
                if ("standard".equals(v)) {
                    BpmnXml.ensureChild(el, STANDARD_LOOP);
                } else if ("parallel".equals(v) || "sequential".equals(v)) {
                    Element mi = BpmnXml.ensureChild(el, MULTI_LOOP);
                    mi.removeAttribute("isSequential");
                    if ("sequential".equals(v)) {
                        mi.setAttribute("isSequential", "true");
                    }
                }
            });
        };
    }

    // ================================================================ reusable field builders

    private static Element live(BpmnDocument doc, String id) {
        return id == null ? null : doc.findElementById(id);
    }

    /** Walks direct BPMN children by local name. Returns null when any step is missing. */
    private static Element walk(Element start, String... path) {
        Element cur = start;
        for (String p : path) {
            if (cur == null) {
                return null;
            }
            cur = BpmnXml.findChild(cur, p);
        }
        return cur;
    }

    private static boolean same(String current, String next) {
        return current.equals(next == null ? "" : next);
    }

    private static Supplier<String> attrGetter(BpmnDocument doc, String id, String attr, String def, String... path) {
        return () -> {
            Element el = walk(live(doc, id), path);
            return el == null || !el.hasAttribute(attr) ? def : el.getAttribute(attr);
        };
    }

    private static Supplier<Boolean> boolGetter(BpmnDocument doc, String id, String attr, boolean def,
                                                String... path) {
        return () -> {
            Element el = walk(live(doc, id), path);
            if (el == null || !el.hasAttribute(attr)) {
                return def;
            }
            String v = el.getAttribute(attr).trim();
            return "true".equals(v) || "1".equals(v);
        };
    }

    private static Supplier<String> childTextGetter(BpmnDocument doc, String id, String child, String... path) {
        return () -> {
            Element owner = walk(live(doc, id), path);
            Element c = BpmnXml.findChild(owner, child);
            return c == null ? "" : c.getTextContent();
        };
    }

    private static Supplier<String> childLanguageGetter(BpmnDocument doc, String id, String child, String... path) {
        return () -> {
            Element owner = walk(live(doc, id), path);
            Element c = BpmnXml.findChild(owner, child);
            return c == null ? "" : c.getAttribute("language");
        };
    }

    /** Attribute setter. Blank or default values remove the attribute. */
    private static Function<String, ICommand> attrSetter(BpmnDocument doc, String label, String id, String attr,
                                                         String def, Supplier<String> get, String... path) {
        return v -> {
            String value = v == null ? "" : v;
            if (same(get.get(), value)) {
                return null;
            }
            return new ElementEditCommand(doc, label, id, el -> {
                Element owner = walk(el, path);
                if (owner == null) {
                    return;
                }
                if (value.isBlank() || value.equals(def)) {
                    owner.removeAttribute(attr);
                } else {
                    owner.setAttribute(attr, value);
                }
            });
        };
    }

    /** Boolean attribute setter. A null {@code writeDefault} means "always write explicitly". */
    private static Function<Boolean, ICommand> boolSetter(BpmnDocument doc, String label, String id, String attr,
                                                          Boolean writeDefault, Supplier<Boolean> get,
                                                          String... path) {
        return v -> {
            if (v == null || v.equals(get.get())) {
                return null;
            }
            return new ElementEditCommand(doc, label, id, el -> {
                Element owner = walk(el, path);
                if (owner == null) {
                    return;
                }
                if (writeDefault != null && v.equals(writeDefault)) {
                    owner.removeAttribute(attr);
                } else {
                    owner.setAttribute(attr, v ? "true" : "false");
                }
            });
        };
    }

    private static Function<String, ICommand> childTextSetter(BpmnDocument doc, String id, String child,
                                                              Supplier<String> get, String... path) {
        return v -> {
            String value = v == null ? "" : v;
            if (same(get.get(), value)) {
                return null;
            }
            return new ElementEditCommand(doc, "Set " + child, id, el -> {
                Element owner = walk(el, path);
                if (owner != null) {
                    BpmnXml.setText(owner, child, value);
                }
            });
        };
    }

    private static TextField textAttrField(BpmnDocument doc, String label, String tip, boolean multi, String id,
                                           String attr, String... path) {
        Supplier<String> get = attrGetter(doc, id, attr, "", path);
        return new TextField(label, tip, multi, get,
                attrSetter(doc, "Set " + attr, id, attr, "", get, path));
    }

    /** Read-only: the host activity as "name (id)", or the id alone when the activity is unnamed. */
    private static TextField attachedToField(BpmnDocument doc, String id) {
        Supplier<String> host = () -> {
            Element ev = live(doc, id);
            String ref = ev == null ? "" : ev.getAttribute("attachedToRef");
            Element activity = ref.isBlank() ? null : doc.findElementById(ref);
            if (activity == null) {
                return ref;
            }
            String name = activity.getAttribute("name");
            return name.isBlank() ? ref : name + " (" + ref + ")";
        };
        return new TextField("Attached to",
                "The activity this boundary event is attached to. Place the event on the activity in the diagram to"
                        + " change it. Example: `Review order (Task_1)`.",
                false, host, v -> null);
    }

    private static BooleanField boolAttrField(BpmnDocument doc, String label, String tip, String id, String attr,
                                              boolean getDefault, Boolean writeDefault, String... path) {
        Supplier<Boolean> get = boolGetter(doc, id, attr, getDefault, path);
        return new BooleanField(label, tip, get, boolSetter(doc, "Set " + attr, id, attr, writeDefault, get, path));
    }

    private static ChoiceField choiceAttrField(BpmnDocument doc, String label, String tip, String id, String attr,
                                               String def, List<Choice> choices, String... path) {
        Supplier<String> get = attrGetter(doc, id, attr, def, path);
        return new ChoiceField(label, tip, choices, get,
                attrSetter(doc, "Set " + attr, id, attr, def, get, path));
    }

    /** Expression child text (tFormalExpression). {@code path} leads to the owner of the child. */
    private static TextField exprField(BpmnDocument doc, String label, String tip, boolean multi, String id,
                                       String child, String... path) {
        Supplier<String> get = childTextGetter(doc, id, child, path);
        return new TextField(label, tip, multi, get, exprTextSetter(doc, id, child, get, path));
    }

    /** The same field with presentation hints (feedback, height, font). Used where a field needs live checks. */
    private static TextField withHints(TextField f, TextHints hints) {
        return f.withHints(hints);
    }

    private static TextField exprLangField(BpmnDocument doc, String label, String tip, String id, String child,
                                           String... path) {
        Supplier<String> get = childLanguageGetter(doc, id, child, path);
        return new TextField(label, tip, false, get, exprLanguageSetter(doc, id, child, get, path));
    }

    private static Function<String, ICommand> exprTextSetter(BpmnDocument doc, String id, String child,
                                                             Supplier<String> get, String... path) {
        return v -> {
            String value = v == null ? "" : v;
            if (same(get.get(), value)) {
                return null;
            }
            return new ElementEditCommand(doc, "Set " + child, id, el -> {
                Element owner = walk(el, path);
                if (owner == null) {
                    return;
                }
                Element existing = BpmnXml.findChild(owner, child);
                String lang = existing == null ? null : existing.getAttribute("language");
                BpmnXml.setExpression(owner, child, value, lang);
            });
        };
    }

    private static Function<String, ICommand> exprLanguageSetter(BpmnDocument doc, String id, String child,
                                                                 Supplier<String> get, String... path) {
        return v -> {
            String value = v == null ? "" : v;
            if (same(get.get(), value)) {
                return null;
            }
            return new ElementEditCommand(doc, "Set " + child + " language", id, el -> {
                Element owner = walk(el, path);
                if (owner == null) {
                    return;
                }
                Element existing = BpmnXml.findChild(owner, child);
                String text = existing == null ? "" : existing.getTextContent();
                BpmnXml.setExpression(owner, child, text, value);
            });
        };
    }

    /** Reference attribute to a global definition, with optional create-and-reference in one undo step. */
    private static ReferenceField refField(BpmnDocument doc, String label, String tip, ReferenceKind kind,
                                           String id, String attr, String... path) {
        Supplier<String> get = attrGetter(doc, id, attr, "", path);
        Function<String, ICommand> createNew = kind == ReferenceKind.PROCESS ? null
                : createNamedFunction(doc, label, kind, id, attr, path);
        return new ReferenceField(label, tip, kind, get,
                () -> rootChoices(doc, kind.elementName()),
                attrSetter(doc, "Set " + attr, id, attr, "", get, path), createNew, null);
    }

    /** A catching error reference: with no error selected, the event catches every error. */
    private static ReferenceField catchAnyErrorField(ReferenceField f) {
        return new ReferenceField(f.label(),
                f.tooltip() + " With no error selected, this event catches every error.", f.kind(), f.currentId(),
                f.options(), f.setter(), f.createNewNamed(), "(any error)");
    }

    private static Function<String, ICommand> createNamedFunction(BpmnDocument doc, String label, ReferenceKind kind,
                                                                  String id, String attr, String... path) {
        return name -> {
            String newId = RootElements.nextId(doc, kind.idPrefix());
            List<ICommand> steps = List.of(
                    new AddRootElementCommand(doc, kind.elementName(), newId, name, Map.of()),
                    new ElementEditCommand(doc, label, id, el -> {
                        Element owner = walk(el, path);
                        if (owner != null) {
                            owner.setAttribute(attr, newId);
                        }
                    }));
            return new CompositeCommand("Create " + kind.elementName() + " " + newId, steps);
        };
    }

    private static List<Choice> rootChoices(BpmnDocument doc, String localName) {
        List<Choice> out = new ArrayList<>();
        for (Element el : RootElements.rootElements(doc, localName)) {
            out.add(new Choice(el.getAttribute("id"), RootElements.label(el)));
        }
        return out;
    }

    private static Element resolve(BpmnDocument doc, String elementId) {
        if (elementId == null || elementId.isBlank()) {
            List<Element> processes = doc.getProcesses();
            return processes.isEmpty() ? doc.getDefinitionsElement() : processes.get(0);
        }
        return doc.findElementById(elementId);
    }
}
