package com.bpmnstudio.cli;

import java.util.List;

/** Immutable results model shared by the report writers. */
final class ValidationReport {

    private ValidationReport() {
    }

    /** One reported issue. {@code elementId} is null for file-level findings. */
    record Finding(String severity, String ruleId, String elementId, String message) {
    }

    /** Validation outcome for one file. {@code runtimeId} is null when the file could not be parsed. */
    record FileResult(String path, String runtimeId, List<Finding> findings) {

        boolean hasFindingAtOrAbove(CliOptions.FailOn threshold) {
            return findings.stream().anyMatch(f -> meetsThreshold(f.severity(), threshold));
        }
    }

    record Summary(int files, int errors, int warnings, int infos, int failedFiles, CliOptions.FailOn failOn) {

        static Summary of(List<FileResult> results, CliOptions.FailOn failOn) {
            int errors = 0;
            int warnings = 0;
            int infos = 0;
            int failed = 0;
            for (FileResult file : results) {
                if (file.hasFindingAtOrAbove(failOn)) {
                    failed++;
                }
                for (Finding f : file.findings()) {
                    switch (f.severity()) {
                        case "ERROR" -> errors++;
                        case "WARNING" -> warnings++;
                        default -> infos++;
                    }
                }
            }
            return new Summary(results.size(), errors, warnings, infos, failed, failOn);
        }

        boolean failed() {
            return failedFiles > 0;
        }

        String status() {
            return failed() ? "FAILED" : "PASSED";
        }

        String line() {
            return String.format("Checked %d file(s): %d error(s), %d warning(s), %d info(s); %d file(s) at or above fail-on=%s: %s",
                    files, errors, warnings, infos, failedFiles, failOn.name().toLowerCase(java.util.Locale.ROOT), status());
        }
    }

    /** True when a finding of this severity should fail the build at the given threshold. */
    static boolean meetsThreshold(String severity, CliOptions.FailOn threshold) {
        return switch (threshold) {
            case ERROR -> severity.equals("ERROR");
            case WARNING -> severity.equals("ERROR") || severity.equals("WARNING");
            case NEVER -> false;
        };
    }
}
