package com.bpmnstudio.runtime.activitifamily;

/**
 * One member of the Activiti/Flowable family: its namespace, preferred prefix, and the Java supertypes the
 * property editor uses for class pickers. Flowable-only features are switched on by {@link #flowable()}.
 *
 * <p>Attribute placement follows the engines' converters: attributes of the element itself are in the
 * vendor namespace (for example {@code activiti:class} on a serviceTask), while attributes of
 * nested vendor elements such as {@code <field name stringValue>} or {@code <executionListener event>} are
 * unqualified.
 */
public record ActivitiDialect(String engineName, String preferredPrefix, String namespaceUri, boolean flowable,
                              String javaDelegateType, String executionListenerType,
                              String taskListenerType, String eventListenerType) {

    public static final ActivitiDialect ACTIVITI = new ActivitiDialect(
            "Activiti", "activiti", "http://activiti.org/bpmn", false,
            "org.activiti.engine.delegate.JavaDelegate",
            "org.activiti.engine.delegate.ExecutionListener",
            "org.activiti.engine.delegate.TaskListener",
            "org.activiti.engine.delegate.event.ActivitiEventListener");

    public static final ActivitiDialect FLOWABLE = new ActivitiDialect(
            "Flowable", "flowable", "http://flowable.org/bpmn", true,
            "org.flowable.engine.delegate.JavaDelegate",
            "org.flowable.engine.delegate.ExecutionListener",
            "org.flowable.engine.delegate.TaskListener",
            "org.flowable.common.engine.api.delegate.event.FlowableEventListener");

    /** The other family member, used to detect and convert foreign extensions. */
    public ActivitiDialect other() {
        return flowable ? ACTIVITI : FLOWABLE;
    }
}
