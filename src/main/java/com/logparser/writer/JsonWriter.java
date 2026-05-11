package com.logparser.writer;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON serializer — zero external dependencies.
 * Handles nested Map / Number / String structures from the aggregators.
 */
public class JsonWriter {

    public void write(String filePath, Object data) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.print(toJson(data, 0));
            pw.println();
        }
    }

    private String toJson(Object obj, int indent) {
        if (obj == null)             return "null";
        if (obj instanceof Boolean)  return obj.toString();
        if (obj instanceof Number)   return formatNumber((Number) obj);
        if (obj instanceof String)   return "\"" + escape((String) obj) + "\"";
        if (obj instanceof Map)      return mapToJson((Map<?, ?>) obj, indent);
        if (obj instanceof List)     return listToJson((List<?>) obj, indent);
        return "\"" + escape(obj.toString()) + "\"";
    }

    private String mapToJson(Map<?, ?> map, int indent) {
        if (map.isEmpty()) return "{}";
        String pad = "  ".repeat(indent + 1), close = "  ".repeat(indent);
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<?, ?> e : map.entrySet()) {
            sb.append(pad).append("\"").append(escape(e.getKey().toString()))
              .append("\": ").append(toJson(e.getValue(), indent + 1));
            if (++i < map.size()) sb.append(",");
            sb.append("\n");
        }
        return sb.append(close).append("}").toString();
    }

    private String listToJson(List<?> list, int indent) {
        if (list.isEmpty()) return "[]";
        String pad = "  ".repeat(indent + 1), close = "  ".repeat(indent);
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < list.size(); i++) {
            sb.append(pad).append(toJson(list.get(i), indent + 1));
            if (i < list.size() - 1) sb.append(",");
            sb.append("\n");
        }
        return sb.append(close).append("]").toString();
    }

    private String formatNumber(Number n) {
        double d = n.doubleValue();
        if (d == Math.floor(d) && !Double.isInfinite(d) && Math.abs(d) < 1e15)
            return String.valueOf(n.longValue());
        return String.valueOf(d);
    }

    private String escape(String s) {
        return s.replace("\\","\\\\").replace("\"","\\\"")
                .replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");
    }
}
