package com.bpmnstudio.cli;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.bpmnstudio.runtime.api.GenericBpmnRuntime;
import com.bpmnstudio.runtime.api.ITargetRuntime;

/**
 * Maps a {@code --runtime} value to one installed runtime. Matching is case-insensitive and accepts, in order:
 * the keyword {@code generic}, an exact runtime id, or a short name that identifies exactly one runtime. A short
 * name matches a dot-separated segment of the id after {@code com.bpmnstudio.runtime.} (for example {@code jbpm}
 * for {@code com.bpmnstudio.runtime.jbpm.7}) or the start of the display name.
 */
final class RuntimeSelector {

    static final String GENERIC_KEYWORD = "generic";
    private static final String ID_PREFIX = "com.bpmnstudio.runtime.";

    private RuntimeSelector() {
    }

    /**
     * Returns the runtime named by {@code requested}.
     *
     * @throws UsageException when no runtime matches, or a short name matches several runtimes; the message lists
     *                        the valid ids and short names
     */
    static ITargetRuntime select(String requested, List<ITargetRuntime> runtimes) throws UsageException {
        String wanted = requested.strip();
        if (wanted.equalsIgnoreCase(GENERIC_KEYWORD)) {
            wanted = GenericBpmnRuntime.ID;
        }
        for (ITargetRuntime runtime : runtimes) {
            if (runtime.getId().equalsIgnoreCase(wanted)) {
                return runtime;
            }
        }
        String key = wanted.toLowerCase(Locale.ROOT);
        List<ITargetRuntime> matches = key.isEmpty()
                ? List.of()
                : runtimes.stream().filter(runtime -> matchesShortName(runtime, key)).toList();
        if (matches.size() == 1) {
            return matches.get(0);
        }
        if (matches.isEmpty()) {
            throw new UsageException("unknown runtime '" + requested + "'. " + validChoices(runtimes));
        }
        String ids = matches.stream().map(ITargetRuntime::getId).sorted().collect(Collectors.joining(", "));
        throw new UsageException("ambiguous runtime '" + requested + "' matches " + ids + ". "
                + validChoices(runtimes));
    }

    /** The short name shown in help text: the first segment after {@code com.bpmnstudio.runtime.}. */
    static String shortName(ITargetRuntime runtime) {
        return segments(runtime.getId()).findFirst().orElse(runtime.getId());
    }

    private static boolean matchesShortName(ITargetRuntime runtime, String key) {
        if (segments(runtime.getId()).anyMatch(key::equals)) {
            return true;
        }
        String name = runtime.getName();
        return name != null && name.toLowerCase(Locale.ROOT).startsWith(key);
    }

    private static Stream<String> segments(String id) {
        String stripped = id.startsWith(ID_PREFIX) ? id.substring(ID_PREFIX.length()) : id;
        return Arrays.stream(stripped.toLowerCase(Locale.ROOT).split("\\."));
    }

    private static String validChoices(List<ITargetRuntime> runtimes) {
        String ids = runtimes.stream().map(ITargetRuntime::getId).sorted().collect(Collectors.joining(", "));
        String shortNames = runtimes.stream()
                .map(RuntimeSelector::shortName)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.joining(", "));
        return "Valid ids: " + ids + ". Short names (case-insensitive): " + shortNames + ". Also accepted: auto.";
    }
}
