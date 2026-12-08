package com.bpmnstudio.core.properties;

import java.util.List;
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
        PropertyField.ChoiceField, PropertyField.ReferenceField, PropertyField.ActionField {

    String label();

    String tooltip();

    /** Free text (attribute or expression text). */
    record TextField(String label, String tooltip, boolean multiline,
                     Supplier<String> value, Function<String, ICommand> setter) implements PropertyField {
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
     * kinds that cannot be created here (PROCESS).
     */
    record ReferenceField(String label, String tooltip, ReferenceKind kind,
                          Supplier<String> currentId, Supplier<List<Choice>> options,
                          Function<String, ICommand> setter,
                          Function<String, ICommand> createNewNamed) implements PropertyField {
    }

    /** A button. When {@code enabled} is false the tooltip states why. */
    record ActionField(String label, String tooltip, boolean enabled,
                       Supplier<ICommand> action) implements PropertyField {
    }
}
