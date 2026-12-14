package com.bpmnstudio.runtime.jbpm;

import org.w3c.dom.Element;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataTypeStrategy;
import com.bpmnstudio.core.properties.ItemDefinitionTypes;
import com.bpmnstudio.core.properties.VendorNamespace;

/**
 * jBPM type strategy for data inputs and outputs. The type is the core item definition ({@code itemSubjectRef}).
 * A {@code drools:dtype} attribute, when the element already has one, is read first and kept in step with the type on
 * write; BPMN Studio does not add it to elements that lack it.
 */
final class JbpmDataTypes implements DataTypeStrategy {

    static final JbpmDataTypes INSTANCE = new JbpmDataTypes();

    private static final String DTYPE = "dtype";

    private JbpmDataTypes() {
    }

    @Override
    public String read(BpmnDocument doc, Element dataElement) {
        String dtype = dataElement.getAttributeNS(JbpmTargetRuntime.NS_DROOLS, DTYPE);
        return dtype.isBlank() ? ItemDefinitionTypes.INSTANCE.read(doc, dataElement) : dtype;
    }

    @Override
    public void write(BpmnDocument doc, Element dataElement, String type) {
        ItemDefinitionTypes.INSTANCE.write(doc, dataElement, type);
        if (dataElement.hasAttributeNS(JbpmTargetRuntime.NS_DROOLS, DTYPE)) {
            VendorNamespace.setAttribute(dataElement, JbpmTargetRuntime.NS_DROOLS, "drools", DTYPE,
                    type == null || type.isBlank() ? null : type.trim());
        }
    }
}
