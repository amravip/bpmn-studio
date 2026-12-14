package com.bpmnstudio.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static com.bpmnstudio.cli.CliTestSupport.example;
import static com.bpmnstudio.cli.CliTestSupport.run;
import static com.bpmnstudio.cli.CliTestSupport.writeFile;

class BpmnStudioCliTest {

    private static final String JBPM_ID = "com.bpmnstudio.runtime.jbpm.7";

    @TempDir
    Path tmp;

    @Test
    void validationErrorsSampleFailsWithCoreRules() {
        CliTestSupport.Result r = run("validate", example("validation-errors.bpmn").toString());
        assertEquals(1, r.exit(), r.stdout());
        assertTrue(r.stdout().contains(": ERROR core.endEvent.outgoingFlow "), r.stdout());
        assertTrue(r.stdout().contains(": ERROR core.startEvent.incomingFlow "), r.stdout());
        assertTrue(r.stdout().contains(": ERROR core.gateway.invalidDefaultFlow "), r.stdout());
        assertTrue(r.stdout().contains(": WARNING core.flowNode.disconnected "), r.stdout());
        assertTrue(r.stdout().contains("Checked 1 file(s)"), r.stdout());
    }

    @Test
    void orderApprovalPasses() {
        CliTestSupport.Result r = run("validate", example("order-approval.bpmn").toString());
        assertEquals(0, r.exit(), r.stdout());
    }

    @Test
    void jbpmSampleIsDetectedAsJbpmRuntimeInJson() throws Exception {
        CliTestSupport.Result r = run("validate", "--format", "json", example("jbpm-order-approval.bpmn2").toString());
        assertEquals(0, r.exit(), r.stdout());
        JsonNode file = new ObjectMapper().readTree(r.stdout()).get("files").get(0);
        assertEquals(JBPM_ID, file.get("runtime").asText());
    }

    @Test
    void failOnWarningExitsOneForWarningOnlyFindings() {
        assertEquals(1, run("validate", "--fail-on", "warning", example("validation-errors.bpmn").toString()).exit());
    }

    @Test
    void failOnNeverExitsZeroEvenWithErrors() {
        assertEquals(0, run("validate", "--fail-on", "never", example("validation-errors.bpmn").toString()).exit());
    }

    @Test
    void failOnWarningDoesNotFailWhenOnlyWarningsExist() throws Exception {
        // Keep only the disconnected task: a valid process with one orphan node gives a warning and no error.
        Path file = writeFile(tmp, "warning-only.bpmn", """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL" id="d" targetNamespace="urn:t">
                  <process id="p" isExecutable="true">
                    <startEvent id="s"><outgoing>f1</outgoing></startEvent>
                    <sequenceFlow id="f1" sourceRef="s" targetRef="e"/>
                    <endEvent id="e"><incoming>f1</incoming></endEvent>
                    <task id="orphan" name="Orphan"/>
                  </process>
                </definitions>
                """);
        CliTestSupport.Result strict = run("validate", "--fail-on", "warning", file.toString());
        assertEquals(1, strict.exit(), strict.stdout());
        assertEquals(0, run("validate", file.toString()).exit());
    }

    @Test
    void malformedFileIsReportedAsErrorNotCrash() throws Exception {
        Path file = writeFile(tmp, "broken.bpmn", "<definitions><process>");
        CliTestSupport.Result r = run("validate", file.toString());
        assertEquals(1, r.exit(), r.stdout());
        assertTrue(r.stdout().contains("ERROR cli.file.parseError"), r.stdout());
    }

    @Test
    void doctypeAndExternalEntityAreRejectedAsErrors() throws Exception {
        Path file = writeFile(tmp, "xxe.bpmn", """
                <?xml version="1.0"?>
                <!DOCTYPE definitions [ <!ENTITY ext SYSTEM "file:///etc/passwd"> ]>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">&ext;</definitions>
                """);
        CliTestSupport.Result r = run("validate", "--format", "json", file.toString());
        assertEquals(1, r.exit(), r.stdout());
        JsonNode issue = new ObjectMapper().readTree(r.stdout()).get("files").get(0).get("issues").get(0);
        assertEquals("ERROR", issue.get("severity").asText());
        assertEquals("cli.file.parseError", issue.get("ruleId").asText());
    }

    @Test
    void jsonReportParsesAndSummarises() throws Exception {
        CliTestSupport.Result r = run("validate", "--format", "json", example("validation-errors.bpmn").toString());
        JsonNode root = new ObjectMapper().readTree(r.stdout());
        assertEquals(1, root.get("files").size());
        assertEquals(4, root.get("files").get(0).get("issues").size());
        assertEquals(3, root.get("summary").get("errors").asInt());
        assertEquals(1, root.get("summary").get("warnings").asInt());
        assertEquals("failed", root.get("summary").get("status").asText());
    }

    @Test
    void junitReportIsWellFormedWithFailureForFailingFile() throws Exception {
        CliTestSupport.Result r = run("validate", "--format", "junit",
                example("validation-errors.bpmn").toString(), example("order-approval.bpmn").toString());
        assertEquals(1, r.exit(), r.stdout());
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(r.stdout().getBytes(StandardCharsets.UTF_8)));
        assertEquals("testsuite", doc.getDocumentElement().getTagName());
        assertEquals("2", doc.getDocumentElement().getAttribute("tests"));
        assertEquals("1", doc.getDocumentElement().getAttribute("failures"));
        assertEquals(2, doc.getElementsByTagName("testcase").getLength());
        assertEquals(1, doc.getElementsByTagName("failure").getLength());
    }

    @Test
    void junitEscapesMarkupInFileNamesAndMessages() throws Exception {
        Path file = writeFile(tmp, "a&b (c).bpmn", "<definitions><process>");
        CliTestSupport.Result r = run("validate", "--format", "junit", file.toString());
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(r.stdout().getBytes(StandardCharsets.UTF_8)));
        String name = doc.getElementsByTagName("testcase").item(0).getAttributes().getNamedItem("name").getNodeValue();
        assertTrue(name.endsWith("a&b (c).bpmn"), name);
    }

    @Test
    void directoryScanFindsSamplesAndSkipsTargetFolder() throws Exception {
        Path copy = tmp.resolve("repo");
        Files.createDirectories(copy);
        try (Stream<Path> files = Files.list(example("order-approval.bpmn").getParent())) {
            for (Path src : files.toList()) {
                Files.copy(src, copy.resolve(src.getFileName()));
            }
        }
        Files.createDirectories(copy.resolve("target"));
        Files.copy(example("order-approval.bpmn"), copy.resolve("target").resolve("ignored.bpmn"));
        Files.createDirectories(copy.resolve("node_modules"));
        Files.copy(example("order-approval.bpmn"), copy.resolve("node_modules").resolve("ignored.bpmn"));
        Files.writeString(copy.resolve("readme.txt"), "not BPMN");

        CliTestSupport.Result r = run("validate", "--format", "json", copy.toString());
        JsonNode files = new ObjectMapper().readTree(r.stdout()).get("files");
        assertEquals(5, files.size(), r.stdout());
        List<String> paths = java.util.stream.StreamSupport.stream(files.spliterator(), false)
                .map(n -> n.get("path").asText()).collect(Collectors.toList());
        assertFalse(paths.stream().anyMatch(p -> p.contains("ignored")), paths.toString());
    }

    @Test
    void unknownRuntimeExitsTwo() {
        CliTestSupport.Result r = run("validate", "--runtime", "nope", example("order-approval.bpmn").toString());
        assertEquals(2, r.exit());
        assertTrue(r.stderr().contains(JBPM_ID), r.stderr());
    }

    @Test
    void shortRuntimeNameResolvesToSameRuntimeAsFullId() throws Exception {
        String file = example("jbpm-order-approval.bpmn2").toString();
        CliTestSupport.Result byId = run("validate", "--runtime", JBPM_ID, "--format", "json", file);
        CliTestSupport.Result byShortName = run("validate", "--runtime", "jbpm", "--format", "json", file);
        assertEquals(byId.exit(), byShortName.exit(), byShortName.stderr());
        assertEquals(JBPM_ID, new ObjectMapper().readTree(byShortName.stdout()).get("files").get(0).get("runtime").asText());
    }

    @Test
    void shortRuntimeNameIsCaseInsensitive() throws Exception {
        CliTestSupport.Result r = run("validate", "--runtime", "Flowable", "--format", "json",
                example("order-approval.bpmn").toString());
        assertFalse(r.exit() == 2, r.stderr());
        assertEquals("com.bpmnstudio.runtime.flowable",
                new ObjectMapper().readTree(r.stdout()).get("files").get(0).get("runtime").asText());
    }

    @Test
    void genericKeywordIsCaseInsensitive() throws Exception {
        CliTestSupport.Result r = run("validate", "--runtime", "GENERIC", "--format", "json",
                example("order-approval.bpmn").toString());
        assertEquals(0, r.exit(), r.stderr());
        assertEquals("com.bpmnstudio.runtime.generic",
                new ObjectMapper().readTree(r.stdout()).get("files").get(0).get("runtime").asText());
    }

    @Test
    void unknownShortNameExitsTwoAndListsChoices() {
        CliTestSupport.Result r = run("validate", "--runtime", "camunda", example("order-approval.bpmn").toString());
        assertEquals(2, r.exit());
        assertTrue(r.stderr().contains("unknown runtime 'camunda'"), r.stderr());
        assertTrue(r.stderr().contains("Short names"), r.stderr());
        assertTrue(r.stderr().contains("flowable"), r.stderr());
    }

    @Test
    void shortNameMatchingSeveralRuntimesIsAmbiguous() throws Exception {
        ITargetRuntime one = syntheticRuntime("com.bpmnstudio.runtime.acme.one", "Acme One");
        ITargetRuntime two = syntheticRuntime("com.bpmnstudio.runtime.acme.two", "Acme Two");
        List<ITargetRuntime> runtimes = List.of(one, two);

        UsageException e = assertThrows(UsageException.class, () -> RuntimeSelector.select("acme", runtimes));
        assertTrue(e.getMessage().contains("ambiguous runtime 'acme'"), e.getMessage());
        assertTrue(e.getMessage().contains("com.bpmnstudio.runtime.acme.one"), e.getMessage());
        assertTrue(e.getMessage().contains("com.bpmnstudio.runtime.acme.two"), e.getMessage());
        assertEquals("com.bpmnstudio.runtime.acme.two", RuntimeSelector.select("TWO", runtimes).getId());
        assertEquals(one.getId(), RuntimeSelector.select("com.bpmnstudio.runtime.acme.one", runtimes).getId());
    }

    private static ITargetRuntime syntheticRuntime(String id, String name) {
        return (ITargetRuntime) Proxy.newProxyInstance(ITargetRuntime.class.getClassLoader(),
                new Class<?>[] {ITargetRuntime.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getId" -> id;
                    case "getName" -> name;
                    case "toString" -> id;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
    }

    @Test
    void explicitRuntimeIdIsUsed() throws Exception {
        CliTestSupport.Result r = run("validate", "--runtime", JBPM_ID, "--format", "json",
                example("order-approval.bpmn").toString());
        assertEquals(JBPM_ID, new ObjectMapper().readTree(r.stdout()).get("files").get(0).get("runtime").asText());
    }

    @Test
    void noInputFilesExitsTwo() {
        assertEquals(2, run("validate").exit());
    }

    @Test
    void missingPathExitsTwo() {
        assertEquals(2, run("validate", tmp.resolve("does-not-exist.bpmn").toString()).exit());
    }

    @Test
    void emptyDirectoryHasNoInputFilesAndExitsTwo() throws Exception {
        Files.createDirectories(tmp.resolve("empty"));
        assertEquals(2, run("validate", tmp.resolve("empty").toString()).exit());
    }

    @Test
    void listRuntimesPrintsAllInstalledRuntimes() {
        CliTestSupport.Result r = run("--list-runtimes");
        assertEquals(0, r.exit(), r.stderr());
        assertTrue(r.stdout().contains("com.bpmnstudio.runtime.generic"), r.stdout());
        assertTrue(r.stdout().contains(JBPM_ID), r.stdout());
        assertTrue(r.stdout().contains("com.bpmnstudio.runtime.flowable"), r.stdout());
        assertTrue(r.stdout().contains("com.bpmnstudio.runtime.activiti"), r.stdout());
    }

    @Test
    void outputOptionWritesReportToFile() throws Exception {
        Path report = tmp.resolve("report.json");
        CliTestSupport.Result r = run("validate", "--format", "json", "--output", report.toString(),
                example("order-approval.bpmn").toString());
        assertEquals(0, r.exit(), r.stderr());
        assertEquals(0, new ObjectMapper().readTree(Files.readString(report)).get("summary").get("errors").asInt());
    }
}
