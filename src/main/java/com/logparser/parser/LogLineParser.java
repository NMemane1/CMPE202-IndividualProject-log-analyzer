package com.logparser.parser;

import com.logparser.model.LogEntry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a single raw log line (key=value format) into a {@link LogEntry}.
 *
 * Supports:
 *   - Simple values:  key=value
 *   - Quoted values:  key="some value with spaces"
 *
 * Lines that cannot be parsed (e.g. completely empty or malformed beyond
 * recovery) return an empty Optional so the caller can ignore them.
 *
 * Design Pattern: This class is part of the Template Method / Chain of
 * responsibility setup; it is stateless and reusable across log types.
 */
public class LogLineParser {

    // Matches: key="quoted value"  OR  key=unquoted_value
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("(\\w+)=(?:\"([^\"]*)\"|([^\\s\"]+))");

    /**
     * Parse a raw log line.
     *
     * @param line raw text line from the log file
     * @return a {@link LogEntry} (may have empty fields if line is blank/corrupt)
     */
    public LogEntry parse(String line) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (line == null || line.isBlank()) {
            return new LogEntry(fields);
        }
        Matcher m = TOKEN_PATTERN.matcher(line);
        while (m.find()) {
            String key   = m.group(1);
            // group(2) = quoted content, group(3) = unquoted content
            String value = m.group(2) != null ? m.group(2) : m.group(3);
            fields.put(key, value);
        }
        return new LogEntry(fields);
    }
}
