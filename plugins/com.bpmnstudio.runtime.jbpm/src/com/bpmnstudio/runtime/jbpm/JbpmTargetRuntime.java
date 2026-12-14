package com.bpmnstudio.runtime.jbpm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.bpmnstudio.core.command.ICommand;
import com.bpmnstudio.core.command.SetAttributeCommand;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.DataMappings;
import com.bpmnstudio.core.properties.DataMappings.Input;
import com.bpmnstudio.core.properties.DataMappings.MappingKind;
import com.bpmnstudio.core.properties.DataMappings.Output;
import com.bpmnstudio.core.properties.ExpressionVariable;
import com.bpmnstudio.core.properties.ProcessVariables;
import com.bpmnstudio.core.properties.PropertySection;
import com.bpmnstudio.core.validation.IBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.runtime.api.CustomTaskDescriptor;
import com.bpmnstudio.runtime.api.IQuickFix;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.PaletteEntryDescriptor;
import com.bpmnstudio.runtime.api.PropertyDescriptor;
import com.bpmnstudio.runtime.api.RuntimeDetectionResult;

/**
 * Independently installable jBPM 7.74.1.Final target runtime extension (FR-09).
 */
public final class JbpmTargetRuntime implements ITargetRuntime {

    public static final String ID = "com.bpmnstudio.runtime.jbpm.7";
    public static final String NS_DROOLS = "http://www.jboss.org/drools";
    public static final String NS_BPSIM = "http://www.bpsim.org/schemas/1.0";

    /** Work items per workspace resource path; written from background scan jobs, read from the UI. */
    private final Map<String, List<CustomTaskDescriptor>> discoveredWidTasksByResource = new ConcurrentHashMap<>();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getName() {
        return "jBPM 7.74.1.Final";
    }

    @Override
    public String getEngineVersionRange() {
        return "7.74.1.Final (jBPM 7.x baseline)";
    }

    @Override
    public String getDescription() {
        return "jBPM 7.74.1.Final runtime profile supporting Drools namespaces, human tasks, work item definitions (.wid), and KIE validation.";
    }

    @Override
    public String getNewDiagramTargetNamespace() {
        return "http://www.jboss.org/drools";
    }

    @Override
    public Map<String, String> getVendorNamespaces() {
        return Map.of(
                "drools", NS_DROOLS,
                "bpsim", NS_BPSIM
        );
    }

    @Override
    public RuntimeDetectionResult detect(BpmnDocument document) {
        if (document == null) {
            return RuntimeDetectionResult.NONE;
        }
        Map<String, String> namespaces = document.getNamespaceDeclarations();
        if (namespaces.containsValue(NS_DROOLS)) {
            // The Eclipse BPMN2 Modeler declares this namespace in every file it saves (also for Activiti
            // processes) and adds designer metadata in it, so only settings jBPM executes count as strong evidence.
            if (usesJbpmExecutionSettings(document.getDom().getDocumentElement())) {
                return new RuntimeDetectionResult(95, "Found jBPM/Drools settings in namespace " + NS_DROOLS);
            }
            return new RuntimeDetectionResult(60, "jBPM/Drools namespace declared, but no jBPM process settings used");
        }
        String exporter = document.getExporter();
        if (exporter != null && exporter.toLowerCase().contains("jbpm")) {
            return new RuntimeDetectionResult(90, "Exporter metadata matches jBPM: " + exporter);
        }
        if (namespaces.containsValue(NS_BPSIM)) {
            return new RuntimeDetectionResult(70, "Found BPSim namespace commonly used with jBPM");
        }
        return RuntimeDetectionResult.NONE;
    }

    private static final Set<String> JBPM_EXECUTION_NAMES = Set.of("packageName", "version", "taskName", "adHoc",
            "ruleFlowGroup", "onEntry-script", "onExit-script", "import", "global", "independent", "waitForCompletion");

    /** True when an attribute or element in the Drools namespace is one jBPM executes (not designer metadata). */
    private static boolean usesJbpmExecutionSettings(org.w3c.dom.Element el) {
        if (NS_DROOLS.equals(el.getNamespaceURI()) && JBPM_EXECUTION_NAMES.contains(el.getLocalName())) {
            return true;
        }
        org.w3c.dom.NamedNodeMap attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            org.w3c.dom.Node a = attrs.item(i);
            if (NS_DROOLS.equals(a.getNamespaceURI()) && JBPM_EXECUTION_NAMES.contains(a.getLocalName())) {
                return true;
            }
        }
        for (org.w3c.dom.Node c = el.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof org.w3c.dom.Element child && usesJbpmExecutionSettings(child)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<PropertyDescriptor> getPropertyDescriptors(String bpmnElementLocalName) {
        List<PropertyDescriptor> props = new ArrayList<>();

        props.add(new PropertyDescriptor(
                "jbpm.packageName", "Package Name", "jBPM Process", NS_DROOLS, "drools:packageName", "packageName",
                PropertyDescriptor.FieldType.STRING, "com.example.process", List.of(), Set.of("process"),
                "KIE package that contains this process in the jBPM project (drools:packageName). Use the package"
                        + " name of the project that deploys the process. Example: `com.example.process`."));
        props.add(new PropertyDescriptor(
                "jbpm.version", "Process Version", "jBPM Process", NS_DROOLS, "drools:version", "version",
                PropertyDescriptor.FieldType.STRING, "1.0", List.of(), Set.of("process"),
                "Version label of this process in the jBPM deployment (drools:version). Change it when the process"
                        + " changes, so that revisions can be told apart. Example: `1.1`."));
        props.add(new PropertyDescriptor(
                "jbpm.adHoc", "Ad-Hoc Process", "jBPM Process", NS_DROOLS, "drools:adHoc", "adHoc",
                PropertyDescriptor.FieldType.BOOLEAN, "false", List.of("true", "false"), Set.of("process"),
                "Marks the process as ad hoc (drools:adHoc), so that a user can choose which activities to run instead of"
                        + " following a fixed flow. Written as adHoc; the default is false."));

        props.add(new PropertyDescriptor(
                "jbpm.taskName", "Work Item Name", "jBPM Task", NS_DROOLS, "drools:taskName", "taskName",
                PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("task", "serviceTask", "userTask"),
                "Name of the WorkItemHandler that runs this task (drools:taskName). The engine looks the handler up by this"
                        + " name, so it must match a handler registered in the engine or a work item definition (.wid) in"
                        + " the project. Example: `Log`."));
        props.add(new PropertyDescriptor(
                "jbpm.ruleFlowGroup", "Ruleflow Group", "jBPM Rules", NS_DROOLS, "drools:ruleFlowGroup", "ruleFlowGroup",
                PropertyDescriptor.FieldType.STRING, "", List.of(), Set.of("businessRuleTask"),
                "Ruleflow group of the Drools rules that this business rule task runs (drools:ruleFlowGroup). The rules in"
                        + " the group are fired when the task is reached. Example: `approval`."));
        props.add(new PropertyDescriptor(
                "jbpm.scriptFormat", "Script Dialect", "jBPM Script", null, "scriptFormat", "scriptFormat",
                PropertyDescriptor.FieldType.ENUM, "http://www.java.com/java",
                List.of("http://www.java.com/java", "http://www.mvel.org/2.0", "http://www.javascript.com/javascript"),
                Set.of("scriptTask"),
                "Language of the script body, given as its dialect URI. Java is the default, MVEL and JavaScript are the"
                        + " other choices. Example: `http://www.mvel.org/2.0` for an MVEL script."));
        props.add(new PropertyDescriptor(
                "jbpm.flowPriority", "Flow Priority", "jBPM Flow", NS_DROOLS, "drools:priority", "priority",
                PropertyDescriptor.FieldType.INTEGER, "1", List.of(), Set.of("sequenceFlow"),
                "Evaluation priority of this outgoing flow when a gateway checks several conditions (drools:priority, a"
                        + " whole number, default 1). Flows with a lower value are checked first. Example: `2`."));

        return props;
    }

    /**
     * jBPM expression variables beyond the process properties that the editor lists from the document: the knowledge
     * context {@code kcontext}, which conditions and scripts of jBPM can read.
     */
    @Override
    public List<PropertySection> getPropertySections(BpmnDocument document, String elementId) {
        return JbpmPropertySections.build(document, elementId);
    }

    /**
     * Data inputs (one per work item parameter) and data outputs (one per result) of a new work item task, with no
     * mappings yet. The parameters are typed with the Java types of the work item definition.
     */
    @Override
    public ICommand customTaskInitializer(BpmnDocument document, String elementId, CustomTaskDescriptor task) {
        if (task == null) {
            return null;
        }
        Map<String, String> params = task.inputParameters() == null ? Map.of() : task.inputParameters();
        Map<String, String> results = task.outputParameters() == null ? Map.of() : task.outputParameters();
        if (params.isEmpty() && results.isEmpty()) {
            return null;
        }
        List<Input> inputs = params.entrySet().stream()
                .map(e -> new Input(e.getKey(), simpleType(e.getValue()), MappingKind.NONE, "", "", -1)).toList();
        List<Output> outputs = results.entrySet().stream()
                .map(e -> new Output(e.getKey(), simpleType(e.getValue()), "", -1)).toList();
        return DataMappings.write(document, elementId, inputs, outputs, JbpmDataTypes.INSTANCE,
                ProcessVariables.Style.PROPERTY);
    }

    /** jBPM writes java.lang types by their simple name (structureRef="String"), as its own designer does. */
    static String simpleType(String type) {
        if (type != null && type.startsWith("java.lang.") && type.indexOf('.', "java.lang.".length()) < 0) {
            return type.substring("java.lang.".length());
        }
        return type;
    }

    @Override
    public List<ExpressionVariable> getExpressionVariables(BpmnDocument document, String elementId) {
        return List.of(new ExpressionVariable("kcontext", "Built-in",
                "The jBPM knowledge context of the running process, for example kcontext.getProcessInstance().",
                "Engine"));
    }

    /** jBPM condition dialects. MVEL is the default when the language is blank. */
    @Override
    public List<String> getConditionLanguages() {
        return List.of("http://www.mvel.org/2.0", "http://www.java.com/java");
    }

    /**
     * Imports declarative {@code .wid} work item definitions safely (data-only, no code execution).
     * Tasks are stored per resource, so re-scanning a file replaces its tasks instead of duplicating them.
     */
    public List<CustomTaskDescriptor> importWidContent(String resourceKey, String widContent) {
        List<CustomTaskDescriptor> parsed = WidParser.parse(widContent);
        discoveredWidTasksByResource.put(resourceKey, List.copyOf(parsed));
        return parsed;
    }

    @Override
    public void onProjectResource(String fileName, String textContent) {
        if (fileName != null && fileName.toLowerCase().endsWith(".wid") && textContent != null) {
            importWidContent(fileName, textContent);
        }
    }

    @Override
    public void forgetProjectResource(String fileName) {
        if (fileName != null) {
            discoveredWidTasksByResource.remove(fileName);
        }
    }

    @Override
    public void forgetProjectResources(String resourceScope) {
        if (resourceScope != null && !resourceScope.isBlank()) {
            discoveredWidTasksByResource.keySet().removeIf(key -> key.startsWith(resourceScope));
        }
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks() {
        return getCustomTasks(null);
    }

    @Override
    public List<CustomTaskDescriptor> getCustomTasks(String resourceScope) {
        boolean scoped = resourceScope != null && !resourceScope.isBlank();
        List<CustomTaskDescriptor> all = new ArrayList<>();
        all.add(new CustomTaskDescriptor(
                "jbpm.builtin.Rest", "REST Service", "jBPM Service Tasks", "task",
                Map.of("drools:taskName", "Rest"),
                Map.of("Url", "java.lang.String", "Method", "java.lang.String", "ContentData", "java.lang.Object"),
                Map.of("Result", "java.lang.Object", "Status", "java.lang.Integer"),
                "Invoke an HTTP REST endpoint using jBPM RestWorkItemHandler"));
        all.add(new CustomTaskDescriptor(
                "jbpm.builtin.Email", "Send Email", "jBPM Service Tasks", "task",
                Map.of("drools:taskName", "Email"),
                Map.of("From", "java.lang.String", "To", "java.lang.String", "Subject", "java.lang.String", "Body", "java.lang.String"),
                Map.of(),
                "Send an email via jBPM EmailWorkItemHandler"));
        all.add(new CustomTaskDescriptor(
                "jbpm.builtin.Log", "Log Message", "jBPM Service Tasks", "task",
                Map.of("drools:taskName", "Log"),
                Map.of("Message", "java.lang.String"),
                Map.of(),
                "Write a log entry via jBPM LogWorkItemHandler"));
        // Same task id in several .wid files is listed once.
        Map<String, CustomTaskDescriptor> widTasksById = new LinkedHashMap<>();
        for (Map.Entry<String, List<CustomTaskDescriptor>> entry : discoveredWidTasksByResource.entrySet()) {
            if (scoped && !entry.getKey().startsWith(resourceScope)) {
                continue;
            }
            for (CustomTaskDescriptor task : entry.getValue()) {
                widTasksById.put(task.id(), task);
            }
        }
        all.addAll(widTasksById.values());
        return Collections.unmodifiableList(all);
    }

    @Override
    public List<PaletteEntryDescriptor> getPaletteEntries() {
        return getPaletteEntries(null);
    }

    @Override
    public List<PaletteEntryDescriptor> getPaletteEntries(String resourceScope) {
        List<PaletteEntryDescriptor> entries = new ArrayList<>();
        for (CustomTaskDescriptor ct : getCustomTasks(resourceScope)) {
            entries.add(new PaletteEntryDescriptor(
                    "palette." + ct.id(),
                    ct.category(),
                    ct.name(),
                    ct.baseBpmnType(),
                    ct.id(),
                    ct.defaultAttributes()));
        }
        return entries;
    }

    @Override
    public List<IBpmnValidator> getValidators() {
        return List.of(new JbpmValidator());
    }

    @Override
    public List<IQuickFix> getQuickFixes(ValidationIssue issue) {
        List<IQuickFix> declare = JbpmQuickFixes.forIssue(issue);
        if (!declare.isEmpty()) {
            return declare;
        }
        if (issue != null && "jbpm.process.missingPackageName".equals(issue.ruleId()) && issue.elementId() != null) {
            return List.of(new IQuickFix() {
                @Override
                public String getId() {
                    return "jbpm.fix.addPackageName";
                }

                @Override
                public String getLabel() {
                    return "Add default drools:packageName='com.example.process'";
                }

                @Override
                public String getPreviewDescription() {
                    return "Adds drools:packageName=\"com.example.process\" and xmlns:drools declaration to the process.";
                }

                @Override
                public ICommand createCommand(BpmnDocument document, ValidationIssue targetIssue) {
                    return new SetAttributeCommand(
                            document,
                            targetIssue.elementId(),
                            NS_DROOLS,
                            "drools:packageName",
                            "packageName",
                            "com.example.process");
                }
            });
        }
        return List.of();
    }
}
