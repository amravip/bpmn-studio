package com.bpmnstudio.core.xml;

/**
 * Standard OMG BPMN 2.0.2 and supporting XML namespace URIs.
 */
public final class BpmnNamespaces {

    public static final String BPMN2 = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    public static final String BPMNDI = "http://www.omg.org/spec/BPMN/20100524/DI";
    public static final String DC = "http://www.omg.org/spec/DD/20100524/DC";
    public static final String DI = "http://www.omg.org/spec/DD/20100524/DI";
    public static final String XSI = "http://www.w3.org/2001/XMLSchema-instance";
    public static final String XPATH = "http://www.w3.org/1999/XPath";
    public static final String XMLNS = "http://www.w3.org/2000/xmlns/";

    private BpmnNamespaces() {
    }

    public static boolean isStandardBpmnNamespace(String uri) {
        if (uri == null || uri.isBlank()) {
            return true;
        }
        return BPMN2.equals(uri)
                || BPMNDI.equals(uri)
                || DC.equals(uri)
                || DI.equals(uri)
                || XSI.equals(uri)
                || XMLNS.equals(uri);
    }
}
