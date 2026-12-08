package com.bpmnstudio.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/**
 * Runs the shaded executable jar in a child JVM ({@code java -jar}), as CI pipelines do.
 * Executed by maven-failsafe after the package phase.
 */
class BpmnStudioCliIT {

    private record Outcome(int exit, String stdout, String stderr) {
    }

    private static Outcome java(String... cliArgs) throws Exception {
        Path jar = Path.of(System.getProperty("cli.jar")).toAbsolutePath();
        Path javaBin = Path.of(System.getProperty("java.home"), "bin", "java");
        List<String> command = new java.util.ArrayList<>(List.of(javaBin.toString(), "-jar", jar.toString()));
        command.addAll(List.of(cliArgs));
        Path stdout = java.nio.file.Files.createTempFile("cli-it-out", ".txt");
        Path stderr = java.nio.file.Files.createTempFile("cli-it-err", ".txt");
        try {
            Process process = new ProcessBuilder(command)
                    .redirectOutput(stdout.toFile())
                    .redirectError(stderr.toFile())
                    .start();
            assertTrue(process.waitFor(120, TimeUnit.SECONDS), "CLI did not finish in time");
            return new Outcome(process.exitValue(),
                    java.nio.file.Files.readString(stdout, StandardCharsets.UTF_8),
                    java.nio.file.Files.readString(stderr, StandardCharsets.UTF_8));
        } finally {
            java.nio.file.Files.deleteIfExists(stdout);
            java.nio.file.Files.deleteIfExists(stderr);
        }
    }

    private static Path example(String name) {
        return Path.of(System.getProperty("cli.examples")).toAbsolutePath().resolve(name);
    }

    @Test
    void listRuntimesFromShadedJar() throws Exception {
        Outcome o = java("--list-runtimes");
        assertEquals(0, o.exit(), o.stderr());
        assertTrue(o.stdout().contains("com.bpmnstudio.runtime.jbpm.7"), o.stdout());
        assertTrue(o.stdout().contains("com.bpmnstudio.runtime.flowable"), o.stdout());
        assertTrue(o.stdout().contains("com.bpmnstudio.runtime.activiti"), o.stdout());
        assertTrue(o.stdout().contains("com.bpmnstudio.runtime.generic"), o.stdout());
    }

    @Test
    void validOrderApprovalSamplesExitZero() throws Exception {
        Outcome o = java("validate", example("order-approval.bpmn").toString(),
                example("jbpm-order-approval.bpmn2").toString());
        assertEquals(0, o.exit(), o.stdout() + o.stderr());
    }

    @Test
    void validationErrorsSampleExitOne() throws Exception {
        Outcome o = java("validate", example("validation-errors.bpmn").toString());
        assertEquals(1, o.exit(), o.stdout() + o.stderr());
        assertTrue(o.stdout().contains("ERROR core.endEvent.outgoingFlow"), o.stdout());
    }

    @Test
    void usageErrorExitTwo() throws Exception {
        assertEquals(2, java("validate", "--runtime", "bogus", example("order-approval.bpmn").toString()).exit());
    }
}
