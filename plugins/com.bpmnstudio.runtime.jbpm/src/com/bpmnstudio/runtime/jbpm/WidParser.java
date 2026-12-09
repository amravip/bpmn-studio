package com.bpmnstudio.runtime.jbpm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.bpmnstudio.runtime.api.CustomTaskDescriptor;

/**
 * Pure-Java data-only parser for jBPM {@code .wid} (Work Item Definition) files (FR-09, NFR-08).
 *
 * <p>NEVER evaluates MVEL, Java, or Groovy code — extracts declarative map entries safely as text.
 */
public final class WidParser {

    private static final Pattern STRING_PROP = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern MAP_BLOCK = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\\[([^\\]]*)\\]", Pattern.DOTALL);
    private static final Pattern PARAM_ENTRY = Pattern.compile("\"([^\"]+)\"\\s*:\\s*new\\s+([A-Za-z0-9_]+)\\s*\\([^)]*\\)");

    private WidParser() {
    }

    public static List<CustomTaskDescriptor> parse(String widContent) {
        List<CustomTaskDescriptor> tasks = new ArrayList<>();
        if (widContent == null || widContent.isBlank()) {
            return tasks;
        }
        String stripped = stripComments(widContent);
        List<String> blocks = extractTopLevelDefinitionBlocks(stripped);
        for (String block : blocks) {
            CustomTaskDescriptor desc = parseSingleBlock(block);
            if (desc != null) {
                tasks.add(desc);
            }
        }
        return tasks;
    }

    private static CustomTaskDescriptor parseSingleBlock(String block) {
        String name = null;
        String displayName = null;
        String category = "jBPM Custom Tasks";
        String description = "";
        Map<String, String> inputs = new LinkedHashMap<>();
        Map<String, String> outputs = new LinkedHashMap<>();

        // Extract nested map blocks first (parameters / results)
        Matcher mapMatcher = MAP_BLOCK.matcher(block);
        StringBuilder remainder = new StringBuilder();
        int lastEnd = 0;
        while (mapMatcher.find()) {
            remainder.append(block, lastEnd, mapMatcher.start());
            lastEnd = mapMatcher.end();
            String key = mapMatcher.group(1);
            String body = mapMatcher.group(2);
            if ("parameters".equals(key)) {
                parseDataTypeMap(body, inputs);
            } else if ("results".equals(key)) {
                parseDataTypeMap(body, outputs);
            }
        }
        remainder.append(block.substring(lastEnd));

        Matcher strMatcher = STRING_PROP.matcher(remainder.toString());
        while (strMatcher.find()) {
            String key = strMatcher.group(1);
            String val = strMatcher.group(2);
            switch (key) {
                case "name" -> name = val;
                case "displayName" -> displayName = val;
                case "category" -> category = val;
                case "documentation", "description" -> description = val;
                default -> {
                    // ignore non-standard keys safely
                }
            }
        }

        if (name == null || name.isBlank()) {
            return null;
        }
        String label = (displayName != null && !displayName.isBlank()) ? displayName : name;
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("drools:taskName", name);
        return new CustomTaskDescriptor(
                "jbpm.wid." + name,
                label,
                category,
                "task",
                defaults,
                inputs,
                outputs,
                description);
    }

    private static void parseDataTypeMap(String body, Map<String, String> target) {
        Matcher m = PARAM_ENTRY.matcher(body);
        while (m.find()) {
            String paramName = m.group(1);
            String dataType = m.group(2);
            target.put(paramName, mapWidDataType(dataType));
        }
    }

    private static String mapWidDataType(String widType) {
        return switch (widType) {
            case "StringDataType" -> "java.lang.String";
            case "IntegerDataType" -> "java.lang.Integer";
            case "FloatDataType" -> "java.lang.Float";
            case "BooleanDataType" -> "java.lang.Boolean";
            case "ListDataType" -> "java.util.List";
            default -> "java.lang.Object";
        };
    }

    /**
     * Removes {@code //} and {@code /* *\/} comments, but only outside string literals, so URLs such as
     * {@code "https://..."} inside a value are left intact.
     */
    private static String stripComments(String src) {
        StringBuilder out = new StringBuilder(src.length());
        int n = src.length();
        int i = 0;
        char quote = 0;
        while (i < n) {
            char c = src.charAt(i);
            if (quote != 0) {
                out.append(c);
                if (c == '\\' && i + 1 < n) {
                    out.append(src.charAt(i + 1));
                    i += 2;
                    continue;
                }
                if (c == quote) {
                    quote = 0;
                }
                i++;
            } else if (c == '"' || c == '\'') {
                quote = c;
                out.append(c);
                i++;
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                // Line comment: drop up to, but not including, the line break.
                i += 2;
                while (i < n && src.charAt(i) != '\n' && src.charAt(i) != '\r') {
                    i++;
                }
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int end = src.indexOf("*/", i + 2);
                out.append(' ');
                i = end < 0 ? n : end + 2;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /**
     * Splits outer `[ [ ... ], [ ... ] ]` WID definitions safely using bracket depth tracking.
     */
    private static List<String> extractTopLevelDefinitionBlocks(String text) {
        List<String> blocks = new ArrayList<>();
        int depth = 0;
        boolean inString = false;
        int blockStart = -1;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && (i == 0 || text.charAt(i - 1) != '\\')) {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }
            if (c == '[') {
                depth++;
                if (depth == 2) {
                    blockStart = i + 1;
                }
            } else if (c == ']') {
                if (depth == 2 && blockStart >= 0) {
                    blocks.add(text.substring(blockStart, i));
                    blockStart = -1;
                }
                depth = Math.max(0, depth - 1);
            }
        }
        return blocks;
    }
}
