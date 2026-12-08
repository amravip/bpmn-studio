package com.bpmnstudio.cli;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Parsed command-line options for {@code validate} and {@code --list-runtimes}. */
final class CliOptions {

    static final String AUTO_RUNTIME = "auto";

    enum Format { TEXT, JSON, JUNIT }

    enum FailOn { ERROR, WARNING, NEVER }

    boolean help;
    boolean listRuntimes;
    String runtime = AUTO_RUNTIME;
    FailOn failOn = FailOn.ERROR;
    Format format = Format.TEXT;
    Path output;
    final List<String> inputs = new ArrayList<>();

    static CliOptions parse(String[] args) throws UsageException {
        CliOptions opts = new CliOptions();
        List<String> positionals = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                if (arg.equals("-h")) {
                    opts.help = true;
                } else if (arg.startsWith("-")) {
                    throw new UsageException("unknown option: " + arg);
                } else {
                    positionals.add(arg);
                }
                continue;
            }
            String name = arg;
            String inlineValue = null;
            int eq = arg.indexOf('=');
            if (eq > 0) {
                name = arg.substring(0, eq);
                inlineValue = arg.substring(eq + 1);
            }
            String value = null;
            if (name.equals("--runtime") || name.equals("--fail-on") || name.equals("--format") || name.equals("--output")) {
                if (inlineValue != null) {
                    value = inlineValue;
                } else if (i + 1 < args.length) {
                    value = args[++i];
                } else {
                    throw new UsageException("option " + name + " requires a value");
                }
            }
            switch (name) {
                case "--help" -> opts.help = true;
                case "--list-runtimes" -> opts.listRuntimes = true;
                case "--runtime" -> opts.runtime = value.strip();
                case "--fail-on" -> opts.failOn = parseFailOn(value);
                case "--format" -> opts.format = parseFormat(value);
                case "--output" -> opts.output = parseOutput(value);
                default -> throw new UsageException("unknown option: " + name);
            }
        }
        if (opts.help || opts.listRuntimes) {
            return opts;
        }
        if (positionals.isEmpty()) {
            throw new UsageException("missing command (expected 'validate')");
        }
        if (!positionals.get(0).equals("validate")) {
            throw new UsageException("unknown command: " + positionals.get(0) + " (expected 'validate')");
        }
        opts.inputs.addAll(positionals.subList(1, positionals.size()));
        if (opts.inputs.isEmpty()) {
            throw new UsageException("no input files: pass at least one file or directory");
        }
        return opts;
    }

    private static FailOn parseFailOn(String value) throws UsageException {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "error" -> FailOn.ERROR;
            case "warning" -> FailOn.WARNING;
            case "never" -> FailOn.NEVER;
            default -> throw new UsageException("invalid --fail-on '" + value + "' (use error, warning or never)");
        };
    }

    private static Format parseFormat(String value) throws UsageException {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "text" -> Format.TEXT;
            case "json" -> Format.JSON;
            case "junit" -> Format.JUNIT;
            default -> throw new UsageException("invalid --format '" + value + "' (use text, json or junit)");
        };
    }

    private static Path parseOutput(String value) throws UsageException {
        try {
            return Path.of(value);
        } catch (InvalidPathException e) {
            throw new UsageException("invalid --output path: " + value);
        }
    }
}
