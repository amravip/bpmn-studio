package com.bpmnstudio.runtime.api;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;

/**
 * Versioned public Service Provider Interface (SPI) for independently installable
 * BPMN 2.0 target-runtime extensions (FR-07, FR-08).
 */
public interface ITargetRuntime {

    String getId();

    String getName();

    String getEngineVersionRange();

    String getDescription();

    /**
     * Map of preferred namespace prefix -> vendor namespace URI owned by this runtime.
     */
    default Map<String, String> getVendorNamespaces() {
        return Map.of();
    }

    /**
     * The {@code targetNamespace} this engine's own tools write on new diagrams, or {@code null} for the
     * engine-neutral default. Only used when a diagram is created; existing files are never changed.
     */
    default String getNewDiagramTargetNamespace() {
        return null;
    }

    /**
     * Inspects a BPMN document for engine-specific namespaces, attributes, or exporter metadata.
     * Must NEVER mutate the document or execute model scripts.
     */
    default RuntimeDetectionResult detect(BpmnDocument document) {
        return RuntimeDetectionResult.NONE;
    }

    /**
     * Declares render/create/edit/preserve/execute support for a BPMN 2.0 element local name.
     * Existing unsupported nodes must ALWAYS keep PRESERVE and RENDER so they are never hidden or erased (FR-07).
     */
    default Set<CapabilityLevel> getCapabilities(String bpmnElementLocalName) {
        return EnumSet.allOf(CapabilityLevel.class);
    }

    default List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        return List.of();
    }

    /**
     * Engine-specific property sections for one element, shown after the core BPMN sections. Unlike
     * {@link #getPropertyDescriptors(String)}, sections can edit nested extension XML (listeners, field
     * injection, form properties, variable mappings) through table and class fields. Every setter must
     * return a single undoable command. Called on the UI thread for each refresh, so it must be cheap and
     * must never mutate the document.
     *
     * @param elementId id of the selected element; never blank
     */
    default List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        return List.of();
    }

    /**
     * Variables that an expression of the element can read, for the expression editor and the Ctrl+Space proposals.
     * Include the engine variables (for example the execution, task or form properties of the engine); the core
     * variables declared by the document (process properties, data objects, multi-instance items) are added by the
     * editor, so runtimes need not repeat them. Duplicate names are shown once. Must be cheap, never mutate the
     * document and never evaluate an expression.
     *
     * @param elementId id of the selected element; never blank
     */
    default List<ExpressionVariable> getExpressionVariables(BpmnDocument document, String elementId) {
        return List.of();
    }

    /**
     * Expression languages that the engine knows for conditions ({@code conditionExpression} and conditional events),
     * offered on Ctrl+Space in the "Condition language" fields. Blank (the engine default) is not listed. Any other
     * language can still be typed. The default is an empty list.
     */
    default List<String> getConditionLanguages() {
        return List.of();
    }

    /**
     * Java classes the document names (delegates, listeners, exception classes) so the IDE can check them
     * against the project's build path. Must be cheap, never mutate the document and never load classes.
     */
    default List<ClassReference> getClassReferences(BpmnDocument document) {
        return List.of();
    }

    default List<CustomTaskDescriptor> getCustomTasks() {
        return List.of();
    }

    default List<PaletteEntryDescriptor> getPaletteEntries() {
        return List.of();
    }

    default List<IBpmnValidator> getValidators() {
        return List.of();
    }

    default List<IQuickFix> getQuickFixes(ValidationIssue issue) {
        return List.of();
    }

    /**
     * Receives declarative text resources discovered in the user's Eclipse project
     * (such as {@code .wid} work item definitions) as plain data.
     * Implementations MUST NOT execute scripts or load arbitrary user classes (NFR-08).
     */
    default void onProjectResource(String fileName, String textContent) {
    }

    /**
     * Forgets a declarative resource previously passed to {@link #onProjectResource(String, String)} under the same
     * {@code fileName}, because the file was deleted, moved away or changed. Runtimes that keep nothing per resource
     * need not override this. Called from the workspace listener, so it must not touch the UI.
     */
    default void forgetProjectResource(String fileName) {
    }

    /**
     * Engine content that a new custom task needs beyond its default attributes, for example the data inputs and
     * outputs declared by a work item definition. The editor runs the returned command in the same undo step as the
     * default attributes, right after the element is added. Return null when there is nothing to add (the default).
     * The command must not change the element's id, and must only be built from the given descriptor.
     *
     * @param elementId id of the new element; never blank
     * @param task the custom task that was placed; never null
     */
    default ICommand customTaskInitializer(BpmnDocument document, String elementId, CustomTaskDescriptor task) {
        return null;
    }

    /**
     * Custom tasks visible to one project. {@code resourceScope} is a prefix of the resource names passed to
     * {@link #onProjectResource(String, String)} (the editor passes {@code "/<projectName>/"}). A null or blank scope
     * means unscoped and behaves exactly like {@link #getCustomTasks()}. Implementations that keep per-resource tasks
     * return the built-in tasks plus only the tasks of resources whose name starts with the scope.
     */
    default List<CustomTaskDescriptor> getCustomTasks(String resourceScope) {
        return getCustomTasks();
    }

    /**
     * Forgets every resource previously passed to {@link #onProjectResource(String, String)} whose name starts with
     * {@code resourceScope}, so a project's resources can be rebuilt from what currently exists in the workspace. A null
     * or blank scope is a no-op. Runtimes that keep nothing per resource need not override this.
     */
    default void forgetProjectResources(String resourceScope) {
    }

    /**
     * Palette entries visible to one project, the scoped form of {@link #getPaletteEntries()}. The editor passes its
     * project scope ({@code "/<projectName>/"}), so only that project's declarative resources contribute entries.
     * A null or blank scope means unscoped. Runtimes whose palette does not depend on project resources need not
     * override this.
     */
    default List<PaletteEntryDescriptor> getPaletteEntries(String resourceScope) {
        return getPaletteEntries();
    }
}
