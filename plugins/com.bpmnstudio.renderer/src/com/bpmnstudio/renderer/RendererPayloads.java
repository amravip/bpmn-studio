package com.bpmnstudio.renderer;

import java.util.List;

/**
 * Builds the JSON payloads the canvas host consumes. The renderer sends them as JavaScript string literals
 * (see {@link SwtBpmnJsRenderer#toJsString(String)}), and the page parses them with {@code JSON.parse}, so no
 * user-controlled text is ever placed into script source unescaped.
 */
public final class RendererPayloads {

    private RendererPayloads() {
    }

    /** Serializes palette entries as a JSON array of objects with id, group, label and bpmnLocalName. */
    public static String paletteEntriesJson(List<IBpmnRenderer.PaletteEntry> entries) {
        StringBuilder sb = new StringBuilder("[");
        if (entries != null) {
            boolean first = true;
            for (IBpmnRenderer.PaletteEntry entry : entries) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append('{');
                appendField(sb, "id", entry.id());
                sb.append(',');
                appendField(sb, "group", entry.group());
                sb.append(',');
                appendField(sb, "label", entry.label());
                sb.append(',');
                appendField(sb, "bpmnLocalName", entry.bpmnLocalName());
                sb.append('}');
            }
        }
        return sb.append(']').toString();
    }

    /** A JSON string literal with the escapes JSON requires, including every control character. */
    public static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2);
        sb.append('"');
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

    private static void appendField(StringBuilder sb, String name, String value) {
        sb.append('"').append(name).append("\":").append(jsonString(value));
    }
}
