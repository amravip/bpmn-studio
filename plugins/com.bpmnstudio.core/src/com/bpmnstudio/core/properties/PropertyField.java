package com.bpmnstudio.core.properties;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import com.bpmnstudio.core.command.ICommand;

/**
 * UI-independent description of one editable property.
 *
 * <p>Getters read the live DOM each time they are called. Setters return {@code null} when the
 * requested value equals the current one, so the UI can skip a no-op edit. Every non-null command is
 * undoable through {@code CommandStack}.
 */
public sealed interface PropertyField permits PropertyField.TextField, PropertyField.BooleanField,
        PropertyField.ChoiceField, PropertyField.ReferenceField, PropertyField.ActionField,
        PropertyField.ClassField, PropertyField.TableField {

    String label();

    /**
     * The help text of the field. It is shown as the hover tooltip and in the field help popup (the "i" icon,
     * Ctrl+F1). Write 1 to 3 sentences on what the field does and when to use it, then the accepted format with one
     * concrete example. Text in backticks is shown in a monospace font, for example {@code `${initiator}`}. Every
     * field must have help of at least 40 characters (enforced by the test suite); expression fields include an
     * "Example:" with an expression.
     */
    String tooltip();

    /** A message about the value being typed, shown while the user edits. ERROR and WARNING also decorate the field. */
    record Feedback(Feedback.Level level, String message) {

        public enum Level {
            ERROR, WARNING,
            /** Neutral explanation or preview of what the value means. */
            INFO
        }
    }

    /**
     * Presentation hints for a {@link TextField}. {@code visibleLines} sets the height of a multi-line field (0 keeps
     * the default). {@code monospace} selects the text font. {@code feedback} checks the typed text on every change;
     * null means the field shows no feedback. It never blocks the commit.
     *
     * <p>{@code expression} marks a field that takes an expression (such as {@code ${order.total > 10}}). The UI then
     * shows an expression marker, an Edit... button that opens the expression editor, and offers the expression
     * variables of the element on Ctrl+Space. {@code suggestions} are extra values offered on Ctrl+Space, such as the
     * condition languages of an engine; they do not restrict what the user may type.
     */
    record TextHints(int visibleLines, boolean monospace, Function<String, Feedback> feedback, boolean expression,
                     List<String> suggestions) {

        public static final TextHints NONE = new TextHints(0, false, null, false, List.of());

        public TextHints {
            suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
        }

        /** Hints without expression or suggestions. */
        public TextHints(int visibleLines, boolean monospace, Function<String, Feedback> feedback) {
            this(visibleLines, monospace, feedback, false, List.of());
        }

        /** Hints for an expression: monospace text with the expression marker, Edit... and variable proposals. */
        public static TextHints expression(int visibleLines, Function<String, Feedback> feedback) {
            return new TextHints(visibleLines, true, feedback, true, List.of());
        }

        /** These hints with the given Ctrl+Space suggestions. */
        public TextHints withSuggestions(List<String> values) {
            return new TextHints(visibleLines, monospace, feedback, expression, values);
        }
    }

    /** Free text (attribute or expression text). */
    record TextField(String label, String tooltip, boolean multiline,
                     Supplier<String> value, Function<String, ICommand> setter, TextHints hints)
            implements PropertyField {

        public TextField {
            hints = hints == null ? TextHints.NONE : hints;
        }

        public TextField(String label, String tooltip, boolean multiline,
                         Supplier<String> value, Function<String, ICommand> setter) {
            this(label, tooltip, multiline, value, setter, TextHints.NONE);
        }

        /** This field with other presentation hints; the value and the setter are unchanged. */
        public TextField withHints(TextHints newHints) {
            return new TextField(label, tooltip, multiline, value, setter, newHints);
        }
    }

    record BooleanField(String label, String tooltip,
                        Supplier<Boolean> value, Function<Boolean, ICommand> setter) implements PropertyField {
    }

    record ChoiceField(String label, String tooltip, List<Choice> choices,
                       Supplier<String> value, Function<String, ICommand> setter) implements PropertyField {
    }

    /**
     * Reference to a global definition by id. {@code createNewNamed} builds one undoable step that adds
     * a new root element with the given name and points the reference at it. It is {@code null} for
     * kinds that cannot be created here (PROCESS). {@code emptyLabel} names the empty choice; null means "(none)".
     */
    record ReferenceField(String label, String tooltip, ReferenceKind kind,
                          Supplier<String> currentId, Supplier<List<Choice>> options,
                          Function<String, ICommand> setter,
                          Function<String, ICommand> createNewNamed, String emptyLabel) implements PropertyField {
    }

    /** A button. When {@code enabled} is false the tooltip states why. */
    record ActionField(String label, String tooltip, boolean enabled,
                       Supplier<ICommand> action) implements PropertyField {
    }

    /**
     * Fully qualified Java class name, for example a JavaDelegate or a listener. The UI offers Browse
     * (types of the editor's Java project that implement one of {@code supertypes}), Create (a new class
     * implementing {@code supertypes.get(0)} with method stubs) and Open. {@code supertypes} may be empty.
     */
    record ClassField(String label, String tooltip, List<String> supertypes,
                      Supplier<String> value, Function<String, ICommand> setter) implements PropertyField {

        public ClassField {
            supertypes = List.copyOf(supertypes);
        }
    }

    /**
     * An editable list of rows held in nested XML, such as listeners, field injections, form properties
     * or variable mappings. The setter receives the complete new row list and returns {@code null} when it
     * equals the current one; otherwise one undoable command that rewrites the rows. Row order is
     * significant (listeners run in document order). {@code nested} is optional: a child table edited per
     * row, such as the injected fields of a listener or the enum values of a form property.
     */
    record TableField(String label, String tooltip, List<Column> columns, NestedTable nested,
                      Supplier<List<Row>> rows, Function<List<Row>, ICommand> setter) implements PropertyField {

        public TableField {
            columns = List.copyOf(columns);
        }
    }

    /** How a {@link Column} is edited. */
    enum ColumnKind {
        /** Plain text. */
        TEXT,
        /** An expression such as {@code ${bean.method()}}; shown in a monospace font. */
        EXPRESSION,
        /** One of {@link Column#choices()}. */
        CHOICE,
        /** {@code "true"} or {@code "false"}; an empty cell means the engine default. */
        BOOLEAN,
        /** A Java class name, edited like {@link ClassField} with {@link Column#supertypes()}. */
        CLASS,
        /**
         * A process variable name. Free text, with suggestions taken from {@link Column#choices()} (typically the
         * variables the process declares). Values that are not suggested are accepted.
         */
        VARIABLE
    }

    /**
     * One column of a {@link TableField}. {@code listed} columns appear in the table itself; every column
     * appears in the row dialog. When {@code dependsOn} is set, the column is shown in the dialog only while
     * the cell {@code dependsOn} holds one of {@code dependsOnValues} (for example a "Class" column shown
     * only when "Type" is {@code class}); hidden cells are written as empty.
     */
    record Column(String key, String header, String tooltip, ColumnKind kind, List<Choice> choices,
                  List<String> supertypes, boolean required, boolean listed,
                  String dependsOn, Set<String> dependsOnValues) {

        public Column {
            Objects.requireNonNull(key, "key");
            choices = choices == null ? List.of() : List.copyOf(choices);
            supertypes = supertypes == null ? List.of() : List.copyOf(supertypes);
            dependsOnValues = dependsOnValues == null ? Set.of() : Set.copyOf(dependsOnValues);
        }

        /** A listed, optional column without choices or dependency. */
        public static Column of(String key, String header, ColumnKind kind, String tooltip) {
            return new Column(key, header, tooltip, kind, List.of(), List.of(), false, true, null, Set.of());
        }

        public boolean isVisibleFor(Map<String, String> cells) {
            return dependsOn == null || dependsOnValues.contains(cells.getOrDefault(dependsOn, ""));
        }
    }

    /** Child table edited inside the row dialog of a {@link TableField}. */
    record NestedTable(String label, List<Column> columns) {

        public NestedTable {
            columns = List.copyOf(columns);
        }
    }

    /** One row: cell values by column key (missing key = empty) and, if the table has one, nested rows. */
    record Row(Map<String, String> cells, List<Row> nested) {

        public Row {
            cells = Map.copyOf(cells);
            nested = nested == null ? List.of() : List.copyOf(nested);
        }

        public Row(Map<String, String> cells) {
            this(cells, List.of());
        }

        public String get(String key) {
            return cells.getOrDefault(key, "");
        }
    }
}
