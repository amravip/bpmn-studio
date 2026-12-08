package com.bpmnstudio.ui;

import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.plugin.AbstractUIPlugin;

/**
 * Descriptor lookup for the icons bundled in {@code icons/}. Each icon ships as {@code name.png} (16 px) and
 * {@code name@2x.png} (32 px); JFace picks the @2x variant automatically on HiDPI displays.
 *
 * <p>Images are created by the owning editor through a {@code LocalResourceManager} and disposed with it.
 */
public final class BpmnImages {

    private static final String TOOLBAR_FOLDER = "icons/etool16/";
    private static final String ELEMENT_FOLDER = "icons/obj16/";

    private BpmnImages() {
    }

    /** Toolbar icon by file base name, e.g. {@code "validate"} or {@code "zoom_in"}. */
    public static ImageDescriptor toolbar(String name) {
        return descriptor(TOOLBAR_FOLDER + name + ".png");
    }

    /** Icon for a BPMN element type, by its local name (e.g. {@code "userTask"}). Unknown types get the fallback. */
    public static ImageDescriptor elementType(String bpmnLocalName) {
        return descriptor(ELEMENT_FOLDER + elementIconName(bpmnLocalName) + ".png");
    }

    /** Base file name (without extension) of the element icon for a BPMN local name. */
    static String elementIconName(String bpmnLocalName) {
        if (bpmnLocalName == null) {
            return "fallback";
        }
        return switch (bpmnLocalName) {
            case "process" -> "process";
            case "task" -> "task";
            case "userTask" -> "user_task";
            case "serviceTask" -> "service_task";
            case "scriptTask" -> "script_task";
            case "sendTask" -> "send_task";
            case "receiveTask" -> "receive_task";
            case "manualTask" -> "manual_task";
            case "businessRuleTask" -> "business_rule_task";
            case "callActivity" -> "call_activity";
            case "subProcess", "adHocSubProcess", "transaction" -> "sub_process";
            case "startEvent" -> "start_event";
            case "endEvent" -> "end_event";
            case "intermediateCatchEvent", "intermediateThrowEvent" -> "intermediate_event";
            case "boundaryEvent" -> "boundary_event";
            case "exclusiveGateway" -> "exclusive_gateway";
            case "parallelGateway" -> "parallel_gateway";
            case "inclusiveGateway" -> "inclusive_gateway";
            case "eventBasedGateway" -> "event_based_gateway";
            case "complexGateway" -> "complex_gateway";
            case "sequenceFlow" -> "sequence_flow";
            case "messageFlow" -> "message_flow";
            case "participant", "lane" -> "participant";
            case "dataObject", "dataObjectReference" -> "data_object";
            case "dataStore", "dataStoreReference" -> "data_store";
            case "textAnnotation" -> "text_annotation";
            case "definitions" -> "definitions";
            default -> "fallback";
        };
    }

    private static ImageDescriptor descriptor(String path) {
        return AbstractUIPlugin.imageDescriptorFromPlugin(BpmnUiActivator.PLUGIN_ID, path);
    }
}
