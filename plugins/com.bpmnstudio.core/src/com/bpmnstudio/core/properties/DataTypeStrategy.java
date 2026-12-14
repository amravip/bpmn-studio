package com.bpmnstudio.core.properties;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;

/**
 * Reads and writes the type of a BPMN data element (a {@code dataInput} or {@code dataOutput}).
 *
 * <p>The core default, {@link ItemDefinitionTypes}, uses {@code itemSubjectRef} and a root
 * {@code itemDefinition}. A runtime may add vendor data on top, for example a {@code drools:dtype}
 * attribute, by implementing this interface. Implementations must only edit the given element and the
 * definitions root, and must run inside an undoable command.
 */
public interface DataTypeStrategy {

    /** The type written on the element, or "" when none is declared. */
    String read(BpmnDocument doc, Element dataElement);

    /** Writes the type on the element. A blank type removes the type information. */
    void write(BpmnDocument doc, Element dataElement, String type);
}
