package com.bpmnstudio.core.properties;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Default BPMN type strategy: {@code itemSubjectRef} points at a root {@code itemDefinition} whose
 * {@code structureRef} holds the type. Item definitions are shared per type, named {@code _<Type>Item}.
 */
public final class ItemDefinitionTypes implements DataTypeStrategy {

    public static final ItemDefinitionTypes INSTANCE = new ItemDefinitionTypes();

    private static final String ITEM_REF = "itemSubjectRef";

    private ItemDefinitionTypes() {
    }

    @Override
    public String read(BpmnDocument doc, Element dataElement) {
        return ItemDefinitions.structureOf(doc, dataElement.getAttribute(ITEM_REF));
    }

    @Override
    public void write(BpmnDocument doc, Element dataElement, String type) {
        if (type == null || type.isBlank()) {
            dataElement.removeAttribute(ITEM_REF);
            return;
        }
        dataElement.setAttribute(ITEM_REF, ItemDefinitions.ensure(doc, "_" + ItemDefinitions.safeId(type) + "Item",
                type.trim()));
    }
}
