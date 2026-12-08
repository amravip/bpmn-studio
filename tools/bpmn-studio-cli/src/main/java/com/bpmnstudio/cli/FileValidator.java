package com.bpmnstudio.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.bpmnstudio.cli.ValidationReport.FileResult;
import com.bpmnstudio.cli.ValidationReport.Finding;
import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.validation.ValidationIssue;
import com.bpmnstudio.core.xml.XmlSecurity;
import com.bpmnstudio.runtime.api.ITargetRuntime;
import com.bpmnstudio.runtime.api.RuntimeRegistry;

/** Runs the editor's validation pipeline on one file. Never throws for bad input files. */
final class FileValidator {

    static final String RULE_READ_ERROR = "cli.file.readError";
    static final String RULE_PARSE_ERROR = "cli.file.parseError";

    private final RuntimeRegistry registry;
    /** Explicit runtime chosen with --runtime, or null for per-file auto detection. */
    private final ITargetRuntime fixedRuntime;

    FileValidator(RuntimeRegistry registry, ITargetRuntime fixedRuntime) {
        this.registry = registry;
        this.fixedRuntime = fixedRuntime;
    }

    FileResult validate(Path file) {
        String display = file.toString();
        byte[] bytes;
        try {
            long size = Files.size(file);
            if (size > XmlSecurity.DEFAULT_MAX_BYTES) {
                return parseError(display, "file exceeds maximum allowed size of "
                        + XmlSecurity.DEFAULT_MAX_BYTES + " bytes");
            }
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            return new FileResult(display, null, List.of(
                    new Finding("ERROR", RULE_READ_ERROR, null, "cannot read file: " + e.getMessage())));
        }

        BpmnDocument doc;
        try {
            doc = BpmnDocument.load(bytes);
        } catch (IOException | RuntimeException e) {
            return parseError(display, String.valueOf(e.getMessage()));
        }

        ITargetRuntime runtime = fixedRuntime != null
                ? fixedRuntime
                : registry.resolve(doc, RuntimeRegistry.ResolutionContext.EMPTY).runtime();

        List<ValidationIssue> issues = registry.validateAll(doc, runtime);
        List<Finding> findings = issues.stream()
                .map(i -> new Finding(i.severity().name(), i.ruleId(), i.elementId(), i.message()))
                .toList();
        return new FileResult(display, runtime.getId(), findings);
    }

    private static FileResult parseError(String display, String message) {
        return new FileResult(display, null, List.of(
                new Finding("ERROR", RULE_PARSE_ERROR, null, "cannot parse BPMN file: " + message)));
    }
}
