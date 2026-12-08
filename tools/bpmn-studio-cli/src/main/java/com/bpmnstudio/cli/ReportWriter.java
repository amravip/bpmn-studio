package com.bpmnstudio.cli;

import java.util.List;
import java.util.Locale;

import com.bpmnstudio.cli.ValidationReport.FileResult;
import com.bpmnstudio.cli.ValidationReport.Finding;
import com.bpmnstudio.cli.ValidationReport.Summary;

/** Renders validation results as text, JSON or JUnit XML. All text is escaped for its format. */
final class ReportWriter {

    private static final String NEWLINE = "\n";

    private ReportWriter() {
    }

    static String render(CliOptions.Format format, List<FileResult> results, Summary summary,
            CliOptions.FailOn failOn) {
        return switch (format) {
            case TEXT -> text(results, summary);
            case JSON -> json(results, summary);
            case JUNIT -> junit(results, failOn);
        };
    }

    /** One line per issue as {@code path:elementId: SEVERITY ruleId message}, then a summary line. */
    static String text(List<FileResult> results, Summary summary) {
        StringBuilder sb = new StringBuilder();
        for (FileResult file : results) {
            for (Finding f : file.findings()) {
                sb.append(file.path());
                if (f.elementId() != null) {
                    sb.append(':').append(f.elementId());
                }
                sb.append(": ").append(f.severity()).append(' ').append(f.ruleId()).append(' ').append(f.message());
                sb.append(NEWLINE);
            }
        }
        sb.append(summary.line()).append(NEWLINE);
        return sb.toString();
    }

    static String json(List<FileResult> results, Summary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("{").append(NEWLINE).append("  \"files\": [");
        for (int i = 0; i < results.size(); i++) {
            FileResult file = results.get(i);
            sb.append(i == 0 ? NEWLINE : ",\n");
            sb.append("    {").append(NEWLINE);
            sb.append("      \"path\": ").append(jsonString(file.path())).append(',').append(NEWLINE);
            sb.append("      \"runtime\": ").append(jsonString(file.runtimeId())).append(',').append(NEWLINE);
            sb.append("      \"issues\": [");
            List<Finding> findings = file.findings();
            for (int j = 0; j < findings.size(); j++) {
                Finding f = findings.get(j);
                sb.append(j == 0 ? NEWLINE : ",\n");
                sb.append("        {\"severity\": ").append(jsonString(f.severity()))
                        .append(", \"ruleId\": ").append(jsonString(f.ruleId()))
                        .append(", \"elementId\": ").append(jsonString(f.elementId()))
                        .append(", \"message\": ").append(jsonString(f.message())).append('}');
            }
            sb.append(findings.isEmpty() ? "]" : NEWLINE + "      ]").append(NEWLINE).append("    }");
        }
        sb.append(results.isEmpty() ? "]," : NEWLINE + "  ],").append(NEWLINE);
        sb.append("  \"summary\": {")
                .append("\"files\": ").append(summary.files())
                .append(", \"errors\": ").append(summary.errors())
                .append(", \"warnings\": ").append(summary.warnings())
                .append(", \"infos\": ").append(summary.infos())
                .append(", \"failedFiles\": ").append(summary.failedFiles())
                .append(", \"failOn\": ").append(jsonString(summary.failOn().name().toLowerCase(Locale.ROOT)))
                .append(", \"status\": ").append(jsonString(summary.status().toLowerCase(Locale.ROOT)))
                .append("}").append(NEWLINE);
        sb.append("}").append(NEWLINE);
        return sb.toString();
    }

    /** One testsuite, one testcase per file, a failure element for each file at or above the threshold. */
    static String junit(List<FileResult> results, CliOptions.FailOn failOn) {
        int failures = 0;
        StringBuilder cases = new StringBuilder();
        for (FileResult file : results) {
            cases.append("  <testcase name=\"").append(xmlEscape(file.path()))
                    .append("\" classname=\"bpmn-studio-cli.validate\">").append(NEWLINE);
            if (file.hasFindingAtOrAbove(failOn)) {
                failures++;
                long count = file.findings().stream()
                        .filter(f -> ValidationReport.meetsThreshold(f.severity(), failOn)).count();
                StringBuilder body = new StringBuilder();
                for (Finding f : file.findings()) {
                    body.append(f.severity()).append(' ');
                    if (f.elementId() != null) {
                        body.append(f.elementId()).append(": ");
                    }
                    body.append(f.ruleId()).append(' ').append(f.message()).append(NEWLINE);
                }
                cases.append("    <failure message=\"").append(xmlEscape(count + " issue(s) at or above " + failOn.name().toLowerCase(Locale.ROOT)))
                        .append("\" type=\"ValidationError\">").append(xmlEscape(body.toString())).append("</failure>")
                        .append(NEWLINE);
            }
            cases.append("  </testcase>").append(NEWLINE);
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + NEWLINE
                + "<testsuite name=\"bpmn-studio-cli\" tests=\"" + results.size() + "\" failures=\"" + failures
                + "\" errors=\"0\" skipped=\"0\">" + NEWLINE
                + cases
                + "</testsuite>" + NEWLINE;
    }

    static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2).append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Escapes XML 1.0 markup characters and drops characters XML 1.0 cannot represent. */
    static String xmlEscape(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&apos;");
                default -> {
                    boolean allowed = c == '\t' || c == '\n' || c == '\r'
                            || (c >= 0x20 && c <= 0xD7FF) || (c >= 0xE000 && c <= 0xFFFD);
                    if (allowed) {
                        sb.append(c);
                    } else if (Character.isHighSurrogate(c) && i + 1 < value.length()
                            && Character.isLowSurrogate(value.charAt(i + 1))) {
                        sb.append(c).append(value.charAt(++i));
                    }
                }
            }
        }
        return sb.toString();
    }
}
