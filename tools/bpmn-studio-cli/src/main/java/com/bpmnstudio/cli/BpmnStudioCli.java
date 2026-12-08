package com.bpmnstudio.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.bpmnstudio.cli.ValidationReport.FileResult;
import com.bpmnstudio.cli.ValidationReport.Summary;
import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/**
 * Command-line BPMN validator for CI pipelines.
 *
 * <p>Exit codes: 0 when no issue reaches the --fail-on threshold, 1 when one does,
 * 2 for usage errors, unreadable paths or no input files.
 */
public final class BpmnStudioCli {

    static final int EXIT_OK = 0;
    static final int EXIT_ISSUES = 1;
    static final int EXIT_USAGE = 2;

    static final String USAGE = """
            Usage: java -jar bpmn-studio-cli.jar validate [options] <file-or-dir>...
                   java -jar bpmn-studio-cli.jar --list-runtimes

            Options:
              --runtime <id|auto|generic>       runtime profile (default: auto, detected per file)
              --fail-on <error|warning|never>   lowest severity that fails the run (default: error)
              --format <text|json|junit>        report format (default: text)
              --output <file>                   write the report to a file instead of stdout
              --list-runtimes                   print runtime ids and names, then exit
              -h, --help                        show this help

            Exit codes: 0 = no issue at or above the threshold, 1 = issues at or above the threshold,
                        2 = usage error, unreadable path or no input files.
            """;

    private BpmnStudioCli() {
    }

    public static void main(String[] args) {
        int exit = run(args, System.out, System.err);
        System.out.flush();
        System.err.flush();
        System.exit(exit);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        CliOptions opts;
        try {
            opts = CliOptions.parse(args);
        } catch (UsageException e) {
            err.println("error: " + e.getMessage());
            err.print(USAGE);
            return EXIT_USAGE;
        }
        if (opts.help) {
            out.print(USAGE);
            return EXIT_OK;
        }

        RuntimeRegistry registry = RuntimeCatalog.createRegistry(err);
        if (opts.listRuntimes) {
            RuntimeCatalog.printRuntimes(registry, out);
            return EXIT_OK;
        }

        try {
            ITargetRuntime fixed = resolveFixedRuntime(registry, opts.runtime);
            List<Path> files = FileCollector.collect(opts.inputs);
            if (files.isEmpty()) {
                throw new UsageException("no input files: no *.bpmn or *.bpmn2 files found in the given paths");
            }

            FileValidator validator = new FileValidator(registry, fixed);
            List<FileResult> results = files.stream().map(validator::validate).toList();
            Summary summary = Summary.of(results, opts.failOn);
            String report = ReportWriter.render(opts.format, results, summary, opts.failOn);

            if (opts.output != null) {
                Files.writeString(opts.output, report, StandardCharsets.UTF_8);
                out.println(summary.line());
            } else {
                out.print(report);
            }
            return summary.failed() ? EXIT_ISSUES : EXIT_OK;
        } catch (UsageException e) {
            err.println("error: " + e.getMessage());
            return EXIT_USAGE;
        } catch (IOException e) {
            err.println("error: cannot write report: " + e.getMessage());
            return EXIT_USAGE;
        }
    }

    /** Returns the explicitly requested runtime, or null for per-file auto detection. */
    private static ITargetRuntime resolveFixedRuntime(RuntimeRegistry registry, String requested)
            throws UsageException {
        if (requested.equals(CliOptions.AUTO_RUNTIME)) {
            return null;
        }
        String id = requested.equals("generic") ? GenericBpmnRuntime.ID : requested;
        return registry.findById(id).orElseThrow(() -> new UsageException(
                "unknown runtime '" + requested + "'. Valid ids: " + validIds(registry)));
    }

    private static String validIds(RuntimeRegistry registry) {
        return Stream.concat(registry.getAllRuntimes().stream().map(ITargetRuntime::getId), Stream.of("auto"))
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
