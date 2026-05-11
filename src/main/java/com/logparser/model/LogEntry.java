package com.logparser.model;

import java.util.Map;

/**
 * Represents a single parsed log entry as a raw key-value map.
 * Design Pattern: This is the base data carrier used by the Strategy pattern
 * to route log lines to the correct classifier and aggregator.
 */
public class LogEntry {

    private final Map<String, String> fields;

    public LogEntry(Map<String, String> fields) {
        this.fields = fields;
    }

    public String get(String key) {
        return fields.get(key);
    }

    public boolean hasKey(String key) {
        return fields.containsKey(key);
    }

    public Map<String, String> getFields() {
        return fields;
    }

    @Override
    public String toString() {
        return "LogEntry" + fields;
    }
}
