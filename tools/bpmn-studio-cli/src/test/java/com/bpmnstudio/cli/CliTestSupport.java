package com.bpmnstudio.cli;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Shared helpers for CLI tests. */
final class CliTestSupport {

    private CliTestSupport() {
    }

    record Result(int exit, String stdout, String stderr) {
    }

    static Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = BpmnStudioCli.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Result(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    /** The repository's examples/diagrams folder, located relative to this module. */
    static Path examples() {
        String configured = System.getProperty("cli.examples");
        Path dir = configured != null
                ? Path.of(configured)
                : Path.of("../../examples/diagrams");
        return dir.toAbsolutePath().normalize();
    }

    static Path example(String name) {
        return examples().resolve(name);
    }

    static Path writeFile(Path dir, String name, String content) throws Exception {
        Files.createDirectories(dir);
        Path file = dir.resolve(name);
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }
}
