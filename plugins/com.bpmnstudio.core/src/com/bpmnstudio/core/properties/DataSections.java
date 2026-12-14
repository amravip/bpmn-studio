package com.bpmnstudio.core.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import org.w3c.dom.Element;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataMappings.Input;
import com.bpmnstudio.core.properties.DataMappings.MappingKind;
import com.bpmnstudio.core.properties.DataMappings.Output;
import com.bpmnstudio.core.properties.PropertyField.Column;
import com.bpmnstudio.core.properties.PropertyField.ColumnKind;
import com.bpmnstudio.core.properties.PropertyField.Row;
import com.bpmnstudio.core.properties.PropertyField.TableField;
import com.bpmnstudio.core.properties.ProcessVariables.Style;
import com.bpmnstudio.core.properties.ProcessVariables.Variable;

/**
 * Engine-neutral property sections for process variables and data mappings, built on {@link ProcessVariables} and
 * {@link DataMappings}. Runtimes choose which elements get which section and pass their engine details in; every edit
 * goes through the commands those classes return.
 */
public final class DataSections {

    /** Java types offered as suggestions for a variable or data element type. Any other type may be typed. */
    public static final List<Choice> COMMON_TYPES = List.of(
            new Choice("String", "String"),
            new Choice("Integer", "Integer"),
            new Choice("Long", "Long"),
            new Choice("Double", "Double"),
            new Choice("Boolean", "Boolean"),
            new Choice("java.util.Date", "java.util.Date"),
            new Choice("Object", "Object"),
            new Choice("java.util.List", "java.util.List"),
            new Choice("java.util.Map", "java.util.Map"));

    private static final String MAPPING_VARIABLE = MappingKind.VARIABLE.name();
    private static final String MAPPING_VALUE = MappingKind.VALUE.name();
    private static final String MAPPING_NONE = MappingKind.NONE.name();

    private DataSections() {
    }

    /**
     * Process variables of a process as a table. {@code valueNs} adds the Initial value column, read and written as the
     * vendor value of each data object (Activiti and Flowable); null leaves it out. Returns null when the element is not
     * a process.
     */
    public static PropertySection processVariables(BpmnDocument doc, String processId, String sectionId, String title,
                                                   Style style, String valueNs, String valuePrefix) {
        Element process = doc.findElementById(processId);
        if (process == null || !"process".equals(process.getLocalName())) {
            return null;
        }
        List<Column> columns = new ArrayList<>();
        columns.add(new Column("name", "Name", style == Style.PROPERTY
                ? "Name of the process variable. Expressions, conditions and data mappings read and write it by this name,"
                        + " so use a plain identifier. Example: `amount`."
                : "Name of the data object. Expressions, conditions and data mappings read and write it by this name,"
                        + " so use a plain identifier. Example: `order`.",
                ColumnKind.TEXT, List.of(), List.of(), true, true, null, Set.of()));
        columns.add(new Column("type", "Type", style == Style.PROPERTY
                ? "Java type of the variable. Pick a suggestion or type a fully qualified class name such as"
                        + " com.acme.Order. Example: `Integer`."
                : "Type of the data object. Pick a suggestion; BPMN Studio stores it as the matching XSD type, for"
                        + " example String becomes xsd:string. Example: `Integer`.",
                ColumnKind.VARIABLE, COMMON_TYPES, List.of(), false, true, null, Set.of()));
        if (valueNs != null) {
            columns.add(new Column("value", "Initial value",
                    "Optional value the variable starts with, written as text and converted by the engine to the"
                            + " variable type. Leave it blank to start without a value. Example: `ACME-1`.",
                    ColumnKind.TEXT, List.of(), List.of(), false, true, null, Set.of()));
        }
        Supplier<List<Row>> rows = () -> ProcessVariables.read(doc, processId, style, valueNs).stream()
                .map(Variable::toRow).toList();
        Function<List<Row>, ICommand> set = newRows -> {
            if (TableRows.key(newRows).equals(TableRows.key(rows.get()))) {
                return null;
            }
            return ProcessVariables.write(doc, processId, style, valueNs, valuePrefix,
                    newRows.stream().map(Variable::fromRow).toList());
        };
        String tip = style == Style.PROPERTY
                ? "Variables of the process. Expressions read and write each one by its name, and a profile that supports"
                        + " data mappings can map them to the inputs and outputs of activities. Example: a variable `amount`"
                        + " of type Integer."
                : "Data objects of the process, typed with XSD types. Expressions read and write each one by its name."
                        + " Example: a data object `order` of type String.";
        return new PropertySection(sectionId, title, List.of(new TableField(title, tip, columns, null, rows, set)));
    }

    /**
     * The data inputs of an activity as a table. Mapping chooses a process variable, a constant value or nothing; the
     * Variable column suggests the variables the enclosing process declares. {@code tooltip} describes the table.
     */
    public static PropertySection dataInputs(BpmnDocument doc, String activityId, String sectionId, String title,
                                             String tooltip, DataTypeStrategy types) {
        Element activity = doc.findElementById(activityId);
        if (activity == null) {
            return null;
        }
        List<Choice> variables = declared(doc, activity);
        List<Column> columns = List.of(
                new Column("name", "Name", "Name of the parameter as the engine passes it to the task, for example the"
                        + " work item parameter name. Example: `Amount`.",
                        ColumnKind.TEXT, List.of(), List.of(), true, true, null, Set.of()),
                new Column("type", "Type", "Java type of the value passed in. Pick a suggestion or type a class name."
                        + " Example: `Integer`.",
                        ColumnKind.VARIABLE, COMMON_TYPES, List.of(), false, true, null, Set.of()),
                new Column("mapping", "Mapping", "Where the value comes from. Process variable copies a variable into the"
                        + " parameter, Value passes a constant, and None leaves the parameter unset.",
                        ColumnKind.CHOICE, List.of(new Choice(MAPPING_VARIABLE, "Process variable"),
                                new Choice(MAPPING_VALUE, "Value"), new Choice(MAPPING_NONE, "None")),
                        List.of(), false, true, null, Set.of()),
                new Column("variable", "Variable", "Process variable whose value is passed in. Suggestions are the variables"
                        + " the process declares; a new name is declared with this type. Example: `amount`.",
                        ColumnKind.VARIABLE, variables, List.of(), false, true, "mapping", Set.of(MAPPING_VARIABLE)),
                new Column("value", "Value", "Constant passed to the parameter, written as plain text. Example:"
                        + " `ManagerReview`.",
                        ColumnKind.EXPRESSION, List.of(), List.of(), false, true, "mapping", Set.of(MAPPING_VALUE)));
        Supplier<List<Row>> rows = () -> DataMappings.inputs(doc, activityId, types).stream().map(Input::toRow).toList();
        Function<List<Row>, ICommand> set = newRows -> {
            if (TableRows.key(newRows).equals(TableRows.key(rows.get()))) {
                return null;
            }
            return DataMappings.write(doc, activityId, newRows.stream().map(Input::fromRow).toList(),
                    DataMappings.outputs(doc, activityId, types), types, Style.PROPERTY);
        };
        return new PropertySection(sectionId, title, List.of(new TableField(title, tooltip, columns, null, rows, set)));
    }

    /** The data outputs of an activity as a table. Variable receives the result when the activity completes. */
    public static PropertySection dataOutputs(BpmnDocument doc, String activityId, String sectionId, String title,
                                              String tooltip, DataTypeStrategy types) {
        Element activity = doc.findElementById(activityId);
        if (activity == null) {
            return null;
        }
        List<Column> columns = List.of(
                new Column("name", "Name", "Name of the result as the engine reports it back, for example the key of the"
                        + " result map. Example: `Result`.",
                        ColumnKind.TEXT, List.of(), List.of(), true, true, null, Set.of()),
                new Column("type", "Type", "Java type of the returned value. Pick a suggestion or type a class name."
                        + " Example: `String`.",
                        ColumnKind.VARIABLE, COMMON_TYPES, List.of(), false, true, null, Set.of()),
                new Column("variable", "Variable", "Process variable that receives the result when the activity completes."
                        + " Leave it blank to ignore the result. Example: `status`.",
                        ColumnKind.VARIABLE, declared(doc, activity), List.of(), false, true, null, Set.of()));
        Supplier<List<Row>> rows = () -> DataMappings.outputs(doc, activityId, types).stream().map(Output::toRow).toList();
        Function<List<Row>, ICommand> set = newRows -> {
            if (TableRows.key(newRows).equals(TableRows.key(rows.get()))) {
                return null;
            }
            return DataMappings.write(doc, activityId, DataMappings.inputs(doc, activityId, types),
                    newRows.stream().map(Output::fromRow).toList(), types, Style.PROPERTY);
        };
        return new PropertySection(sectionId, title, List.of(new TableField(title, tooltip, columns, null, rows, set)));
    }

    /** Declared variable names of the element's process as suggestions for a Variable column. */
    private static List<Choice> declared(BpmnDocument doc, Element element) {
        Element process = ExpressionVariables.enclosingProcess(element);
        List<Choice> out = new ArrayList<>();
        if (process != null) {
            for (String name : ProcessVariables.declaredNames(doc, process.getAttribute("id"))) {
                out.add(new Choice(name, name));
            }
        }
        return out;
    }
}
