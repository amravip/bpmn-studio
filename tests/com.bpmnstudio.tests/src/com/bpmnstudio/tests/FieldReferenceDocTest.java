package com.bpmnstudio.tests;

import static java.util.Map.entry;
import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.BpmnPropertySections;
import com.bpmnstudio.core.properties.Choice;
import com.bpmnstudio.core.properties.PropertyField;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.ColumnKind;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.PropertyField.TextField;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/**
 * Generates the field reference pages under {@code docs/user-guide/fields/} from the help text in the source code, and
 * fails when a committed page is out of date.
 *
 * <p>The fixture and element ids are those of {@link PropertyFieldHelpTest}, so every field that the test suite checks
 * is documented. Regenerate the pages after changing a field label, kind or help text:
 * set the environment variable {@code BPMNSTUDIO_UPDATE_FIELD_DOCS=true} and run {@code mvnw clean install} (the
 * {@code -Dbpmnstudio.updateFieldDocs} property does not reach the forked Tycho test JVM). Otherwise the test only
 * compares the pages.
 *
 * <p>The General section (Name, ID, Documentation) is built by the properties panel, not by the runtimes, so it is
 * described by hand in the index page. Help text must be plain ASCII because the pages are plain ASCII.
 */
public class FieldReferenceDocTest {

    static final String UPDATE_PROPERTY = "bpmnstudio.updateFieldDocs";
    static final String UPDATE_ENV = "BPMNSTUDIO_UPDATE_FIELD_DOCS";
    static final String DOCS_DIR = "docs/user-guide/fields";

    /** Runtime id to page name. The Acme sample runtime is an example for extension authors and is not documented. */
    static final Map<String, String> RUNTIME_PAGES = Map.of(
            "com.bpmnstudio.runtime.generic", "generic",
            "com.bpmnstudio.runtime.jbpm.7", "jbpm",
            "com.bpmnstudio.runtime.flowable", "flowable",
            "com.bpmnstudio.runtime.activiti", "activiti");

    /** Fixture elements that carry no page of their own: the definitions element (its global sections are on the process). */
    static final Set<String> SKIPPED = Set.of("Definitions_1", "Msg_1", "Sig_1", "Err_1", "Esc_1");

    /** Element type heading of each fixture element. Every element of {@link PropertyFieldHelpTest#ELEMENT_IDS} needs one. */
    static final Map<String, String> TYPE_TITLES = Map.ofEntries(
            entry("Process_1", "Process"),
            entry("Start_Plain", "Start event (none)"),
            entry("Start_Timer", "Start event (timer)"),
            entry("Start_Message", "Start event (message)"),
            entry("Start_Signal", "Start event (signal)"),
            entry("Start_Conditional", "Start event (conditional)"),
            entry("Start_EventSub", "Start event (error, in event sub-process)"),
            entry("Catch_Timer", "Intermediate catch event (timer)"),
            entry("Catch_Message", "Intermediate catch event (message)"),
            entry("Catch_Signal", "Intermediate catch event (signal)"),
            entry("Catch_Conditional", "Intermediate catch event (conditional)"),
            entry("Catch_Link", "Intermediate catch event (link)"),
            entry("Throw_Link", "Intermediate throw event (link)"),
            entry("Throw_Signal", "Intermediate throw event (signal)"),
            entry("Throw_Message", "Intermediate throw event (message)"),
            entry("Throw_Escalation", "Intermediate throw event (escalation)"),
            entry("Throw_Plain", "Intermediate throw event (none)"),
            entry("End_Terminate", "End event (terminate)"),
            entry("End_Error", "End event (error)"),
            entry("End_Message", "End event (message)"),
            entry("End_Signal", "End event (signal)"),
            entry("End_Escalation", "End event (escalation)"),
            entry("End_Cancel", "End event (cancel)"),
            entry("End_Compensate", "End event (compensation)"),
            entry("End_Plain", "End event (none)"),
            entry("Gw_Excl", "Exclusive gateway"),
            entry("Gw_Incl", "Inclusive gateway"),
            entry("Gw_Par", "Parallel gateway"),
            entry("Gw_Event", "Event-based gateway"),
            entry("Gw_Complex", "Complex gateway"),
            entry("Svc_Blank", "Service task"),
            entry("Svc_Class", "Service task"),
            entry("Svc_Delegate", "Service task"),
            entry("Svc_Expression", "Service task"),
            entry("Svc_Mail", "Service task"),
            entry("Svc_Shell", "Service task"),
            entry("Svc_Http", "Service task"),
            entry("Script_1", "Script task"),
            entry("Send_1", "Send task"),
            entry("Receive_1", "Receive task"),
            entry("User_1", "User task"),
            entry("User_Multi", "User task"),
            entry("Manual_1", "Manual task"),
            entry("Rule_1", "Business rule task"),
            entry("Call_1", "Call activity"),
            entry("Task_Plain", "Task"),
            entry("Task_Std", "Task"),
            entry("Sub_1", "Subprocess"),
            entry("Sub_Event", "Event sub-process"),
            entry("Bound_Timer", "Boundary event (timer)"),
            entry("Bound_Error", "Boundary event (error)"),
            entry("Bound_Message", "Boundary event (message)"),
            entry("Bound_Signal", "Boundary event (signal)"),
            entry("Flow_1", "Sequence flow"),
            entry("Flow_D", "Sequence flow"),
            entry("Flow_Yes", "Sequence flow"));

    static final String GENERATED_NOTE = "> This page is generated from the help text in the source code by "
            + "`FieldReferenceDocTest`. Do not edit it by hand. Change the help text or the field definition in the "
            + "source, then regenerate it: see [Regenerating the pages](README.md#regenerating-the-pages).";

    static final String INTRO = "Every field that BPMN Studio shows for this runtime, grouped by BPMN element type. "
            + "Each entry gives the kind of the field and its help text. The same help text is shown as a hover "
            + "tooltip on the field label and in the field help popup (Ctrl+F1). See the [field reference index]"
            + "(README.md) for how expression fields work.";

    /** Section of the flow conditions of a gateway, one field per outgoing flow in the editor. */
    static final String BRANCHES = "Branches";

    /** The flow condition rows: their labels name the target of each flow, so the page describes them once. */
    static final String BRANCH_MARKDOWN = "#### Flow condition\n\n"
            + "**Kind:** Expression (multi-line), one per outgoing flow.\n\n"
            + "The condition of an outgoing flow of this gateway. The field is labelled with the target of the flow, and"
            + " the name of the flow is shown with it when the flow has one. The gateway takes the first flow whose"
            + " condition is true. Give every flow a condition except the default flow. Example: `${amount > 1000}`.\n\n";

    /** One field of an element type. {@code markdown} starts with the field heading. */
    record Field(String section, String markdown) {
    }

    @Test
    void fieldReferenceMatchesCommittedPages() throws IOException {
        Path root = repoRoot();
        Path dir = root.resolve(DOCS_DIR);
        boolean update = updateRequested();
        List<String> problems = new ArrayList<>();
        Map<String, String> pages = new TreeMap<>();
        Set<String> seen = new HashSet<>();
        List<ITargetRuntime> runtimes = RuntimeRegistry.getInstance().getAllRuntimes().stream()
                .sorted(Comparator.comparing(ITargetRuntime::getId)).toList();
        for (ITargetRuntime runtime : runtimes) {
            String page = RUNTIME_PAGES.get(runtime.getId());
            if (page == null) {
                continue;
            }
            seen.add(runtime.getId());
            String content = runtimePage(runtime, problems);
            checkAscii(DOCS_DIR + "/" + page + ".md", content, problems);
            pages.put(page + ".md", content);
        }
        assertTrue(seen.containsAll(RUNTIME_PAGES.keySet()), "Runtimes missing from the registry: "
                + RUNTIME_PAGES.keySet().stream().filter(id -> !seen.contains(id)).toList());
        assertTrue(problems.isEmpty(), "Field help must be plain ASCII (no em dashes, curly quotes or other non-ASCII"
                + " characters). Fix these help texts in the source:\n" + String.join("\n", problems));

        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, String> page : pages.entrySet()) {
            Path file = dir.resolve(page.getKey());
            if (update) {
                Files.createDirectories(dir);
                Files.writeString(file, page.getValue(), StandardCharsets.UTF_8);
                continue;
            }
            String committed = Files.exists(file)
                    ? Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n") : null;
            if (!page.getValue().equals(committed)) {
                stale.add(DOCS_DIR + "/" + page.getKey());
            }
        }
        assertTrue(stale.isEmpty(), "Field reference pages are out of date: " + stale
                + ". Run with -D" + UPDATE_PROPERTY + "=true to regenerate them.");
    }

    /** Builds one runtime page: common fields first, then one section per element type. */
    static String runtimePage(ITargetRuntime runtime, List<String> problems) throws IOException {
        String runtimeName = runtime.getName();
        checkAscii(runtimeName, runtimeName, problems);
        BpmnDocument doc = BpmnDocument.fromString(PropertyFieldHelpTest.FIXTURE);
        Map<String, Map<String, Field>> groups = new LinkedHashMap<>();
        for (String id : PropertyFieldHelpTest.ELEMENT_IDS) {
            if (SKIPPED.contains(id)) {
                continue;
            }
            String type = TYPE_TITLES.get(id);
            if (type == null) {
                throw new IllegalStateException("No element type title for fixture element " + id
                        + "; add it to FieldReferenceDocTest.TYPE_TITLES");
            }
            Map<String, Field> fields = groups.computeIfAbsent(type, k -> new LinkedHashMap<>());
            String where = runtimeName + " / " + type;
            List<PropertySection> sections = new ArrayList<>(
                    BpmnPropertySections.forElement(doc, id, runtime.getConditionLanguages()));
            sections.addAll(runtime.getPropertySections(doc, id));
            for (PropertySection section : sections) {
                for (PropertyField field : section.fields()) {
                    if (BRANCHES.equals(section.title())) {
                        // One row per outgoing flow, labelled with the flow's target: described once, not per flow.
                        addField(fields, BRANCHES, BRANCH_MARKDOWN, where, problems);
                    } else {
                        addField(fields, section.title(), fieldMarkdown(field), where, problems);
                    }
                }
            }
            var element = doc.findElementById(id);
            String localName = element == null ? "" : element.getLocalName();
            // The same filter as the properties panel: it hides descriptors for name and for plain attributes that the
            // core sections already edit.
            Set<String> coreAttributes = BpmnPropertySections.editedAttributes(localName);
            for (PropertyDescriptor pd : runtime.getPropertyDescriptors(localName)) {
                if (!pd.appliesTo(localName) || "name".equals(pd.localAttributeName())) {
                    continue;
                }
                boolean plain = pd.namespaceUri() == null || pd.namespaceUri().isBlank();
                if (plain && coreAttributes.contains(pd.localAttributeName())) {
                    continue;
                }
                String section = pd.section() == null ? "Runtime properties" : pd.section();
                addField(fields, section, descriptorMarkdown(pd), where, problems);
            }
        }

        // Fields that every element type shows, in the order of the first element type.
        List<Map<String, Field>> all = new ArrayList<>(groups.values());
        Set<String> common = new LinkedHashSet<>();
        if (!all.isEmpty()) {
            common.addAll(all.get(0).keySet());
            for (Map<String, Field> group : all) {
                common.retainAll(group.keySet());
            }
        }
        Map<String, Field> commonFields = new LinkedHashMap<>();
        if (!all.isEmpty()) {
            for (String key : common) {
                commonFields.put(key, all.get(0).get(key));
            }
        }

        StringBuilder out = new StringBuilder();
        out.append("# Field reference: ").append(runtimeName).append("\n\n");
        out.append(GENERATED_NOTE).append("\n\n");
        out.append(INTRO).append("\n\n");
        out.append("## Contents\n\n");
        if (!commonFields.isEmpty()) {
            out.append("- [Common fields](#common-fields)\n");
        }
        for (String type : groups.keySet()) {
            out.append("- [").append(type).append("](#").append(anchor(type)).append(")\n");
        }
        out.append("\n");
        if (!commonFields.isEmpty()) {
            out.append("## Common fields\n\nThese fields appear on every element type on this page.\n\n");
            appendSections(out, commonFields.values());
        }
        for (Map.Entry<String, Map<String, Field>> group : groups.entrySet()) {
            out.append("## ").append(group.getKey()).append("\n\n");
            List<Field> own = new ArrayList<>();
            for (Map.Entry<String, Field> field : group.getValue().entrySet()) {
                if (!common.contains(field.getKey())) {
                    own.add(field.getValue());
                }
            }
            if (own.isEmpty()) {
                out.append("This element type has no fields beyond the common fields.\n\n");
            } else {
                appendSections(out, own);
            }
        }
        return out.toString().stripTrailing() + "\n";
    }

    private static void addField(Map<String, Field> fields, String section, String markdown, String where,
                                 List<String> problems) {
        String key = section + "\n" + markdown;
        if (fields.containsKey(key)) {
            return;
        }
        checkAscii(where + " / " + section, key, problems);
        fields.put(key, new Field(section, markdown));
    }

    /** Writes the fields grouped by section, in order of first appearance. */
    private static void appendSections(StringBuilder out, Collection<Field> fields) {
        Map<String, List<Field>> bySection = new LinkedHashMap<>();
        for (Field field : fields) {
            bySection.computeIfAbsent(field.section(), k -> new ArrayList<>()).add(field);
        }
        for (Map.Entry<String, List<Field>> section : bySection.entrySet()) {
            out.append("### ").append(section.getKey()).append("\n\n");
            for (Field field : section.getValue()) {
                out.append(field.markdown());
            }
        }
    }

    static String fieldMarkdown(PropertyField field) {
        StringBuilder md = new StringBuilder("#### ").append(displayLabel(field.label())).append("\n\n");
        if (field instanceof TextField text) {
            String kind = text.hints().expression() ? "Expression" : "Text";
            if (text.multiline()) {
                kind = text.hints().expression() ? "Expression (multi-line)" : "Multi-line text";
            }
            md.append("**Kind:** ").append(kind).append(".\n\n");
            if (!text.hints().suggestions().isEmpty()) {
                md.append("Ctrl+Space offers ").append(codeList(text.hints().suggestions())).append(".\n\n");
            }
        } else if (field instanceof PropertyField.BooleanField) {
            md.append("**Kind:** Checkbox.\n\n");
        } else if (field instanceof PropertyField.ChoiceField choice) {
            // The default flow offers the flows of the gateway, which depend on the diagram: name the kind instead.
            if ("Default flow".equals(choice.label())) {
                md.append("**Kind:** Choice. One of the flows that leave this gateway, or (none).\n\n");
            } else {
                md.append("**Kind:** Choice. Allowed values: ").append(choiceList(choice.choices())).append(".\n\n");
            }
        } else if (field instanceof PropertyField.ReferenceField ref) {
            md.append("**Kind:** Reference to an existing `").append(ref.kind().elementName()).append("` element")
                    .append(ref.createNewNamed() == null ? "" : ", or a new one created from this field")
                    .append(".\n\n");
        } else if (field instanceof PropertyField.ClassField klass) {
            md.append("**Kind:** Java class name");
            if (!klass.supertypes().isEmpty()) {
                md.append(", implementing ").append(codeList(klass.supertypes()));
            }
            md.append(".\n\n");
        } else if (field instanceof PropertyField.ActionField) {
            md.append("**Kind:** Button.\n\n");
            // The remove button's tooltip names the elements that refer to the item, which depends on the diagram.
            String help = field.tooltip() == null ? "" : field.tooltip();
            if (help.startsWith("Remove ") || help.startsWith("Referenced by ")) {
                md.append("Removes the item. It is disabled while an element refers to it; its tooltip then names"
                        + " the elements that refer to it.\n\n");
                return md.toString();
            }
        } else if (field instanceof TableField table) {
            md.append("**Kind:** Table, one row per entry. Columns:\n\n");
            appendColumns(md, table.columns());
            if (table.nested() != null) {
                md.append("Each row also has a nested table, ").append(table.nested().label()).append(". Columns:\n\n");
                appendColumns(md, table.nested().columns());
            }
        }
        if (field.tooltip() != null && !field.tooltip().isBlank()) {
            md.append(field.tooltip().strip()).append("\n\n");
        }
        return md.toString();
    }

    static String descriptorMarkdown(PropertyDescriptor pd) {
        String label = pd.label() == null ? pd.id() : pd.label();
        StringBuilder md = new StringBuilder("#### ").append(label).append("\n\n");
        md.append("**Kind:** ").append(descriptorKind(pd)).append(".\n\n");
        if (pd.qualifiedAttributeName() != null) {
            md.append("XML attribute: ").append(code(pd.qualifiedAttributeName())).append(".\n\n");
        }
        if (pd.defaultValue() != null) {
            md.append("Default: ").append(code(pd.defaultValue())).append(".\n\n");
        }
        if (pd.description() != null && !pd.description().isBlank()) {
            md.append(pd.description().strip()).append("\n\n");
        }
        return md.toString();
    }

    private static String descriptorKind(PropertyDescriptor pd) {
        return switch (pd.fieldType()) {
            case STRING -> "Text";
            case BOOLEAN -> "Checkbox";
            case INTEGER -> "Whole number";
            case ENUM -> pd.allowedValues() == null || pd.allowedValues().isEmpty()
                    ? "Choice" : "Choice. Allowed values: " + codeList(pd.allowedValues());
            case EXPRESSION -> "Expression";
            case JAVA_TYPE -> "Java class name";
        };
    }

    private static void appendColumns(StringBuilder md, List<Column> columns) {
        md.append("| Column | Kind | Required | Description |\n");
        md.append("|---|---|---|---|\n");
        for (Column column : columns) {
            String header = column.header() == null ? column.key() : column.header();
            md.append("| ").append(cell(header))
                    .append(" | ").append(cell(columnKind(column)))
                    .append(" | ").append(column.required() ? "Yes" : "No")
                    .append(" | ").append(cell(columnDescription(column, columns)))
                    .append(" |\n");
        }
        md.append("\n");
    }

    private static String columnKind(Column column) {
        return switch (column.kind()) {
            case TEXT -> "Text";
            case EXPRESSION -> "Expression";
            case CHOICE -> "Choice. Allowed values: " + choiceList(column.choices());
            case BOOLEAN -> "Checkbox (true or false; empty means the engine default)";
            case CLASS -> "Java class name";
            case VARIABLE -> "Variable name (free text; suggestions are the process variables)";
        };
    }

    private static String columnDescription(Column column, List<Column> columns) {
        StringBuilder text = new StringBuilder();
        if (column.tooltip() != null) {
            text.append(column.tooltip().strip());
        }
        if (!column.listed()) {
            text.append(" Shown in the row dialog only.");
        }
        if (column.dependsOn() != null) {
            String dependency = column.dependsOn();
            for (Column other : columns) {
                if (other.key().equals(column.dependsOn()) && other.header() != null) {
                    dependency = other.header();
                }
            }
            text.append(" Used only when ").append(code(dependency)).append(" is ")
                    .append(codeList(column.dependsOnValues().stream().sorted().toList())).append(".");
        }
        return text.toString().strip();
    }

    private static String choiceList(List<Choice> choices) {
        if (choices == null || choices.isEmpty()) {
            return "none";
        }
        return choices.stream()
                .map(c -> code(c.value()) + (c.label() == null || c.label().equals(c.value()) ? ""
                        : " (" + c.label() + ")"))
                .collect(joining(", "));
    }

    private static String codeList(List<String> values) {
        return values.stream().map(FieldReferenceDocTest::code).collect(joining(", "));
    }

    private static String code(String value) {
        return value.isEmpty() ? "(empty)" : "`" + value + "`";
    }

    private static String cell(String value) {
        return value.replace("|", "\\|").replace("\r", " ").replace("\n", " ");
    }

    /**
     * The label without the id that the editor appends to global definitions, for example "Name (Msg_1)" is shown as
     * "Name". The page is the same for every diagram, so the fixture id is left out.
     */
    static String displayLabel(String label) {
        return label.replaceAll(" \\([A-Za-z]+_[0-9]+\\)$", "");
    }

    /** GitHub heading anchor for a plain title such as "Event-based gateway". */
    static String anchor(String title) {
        return title.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9 -]", "").replace(' ', '-');
    }

    private static void checkAscii(String where, String text, List<String> problems) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c > 0x7F) {
                String line = text.substring(i, Math.min(text.length(), i + 60)).split("\n")[0];
                problems.add(where + ": non-ASCII character U+" + String.format("%04X", (int) c) + " near \"" + line
                        + "\"");
                return;
            }
        }
    }

    private static boolean updateRequested() {
        return Boolean.getBoolean(UPDATE_PROPERTY) || "true".equalsIgnoreCase(System.getenv(UPDATE_ENV));
    }

    /** The repository root: the nearest ancestor of the working directory that holds AGENTS.md and docs/user-guide. */
    static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("AGENTS.md")) && Files.isDirectory(dir.resolve("docs/user-guide"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("Repository root (AGENTS.md and docs/user-guide) not found above "
                + Path.of("").toAbsolutePath());
    }
}
