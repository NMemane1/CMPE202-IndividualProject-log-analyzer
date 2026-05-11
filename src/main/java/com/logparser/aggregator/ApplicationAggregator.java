package com.logparser.aggregator;

import com.logparser.model.LogEntry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aggregates Application log entries.
 *
 * Counts occurrences of each severity level (ERROR, INFO, WARNING, DEBUG, ...).
 *
 * Output structure:
 * {
 *   "ERROR": 2,
 *   "INFO": 3,
 *   "DEBUG": 1,
 *   "WARNING": 1
 * }
 */
public class ApplicationAggregator implements LogAggregator {

    private final Map<String, Integer> levelCounts = new LinkedHashMap<>();

    @Override
    public void accept(LogEntry entry) {
        String level = entry.get("level");
        if (level == null) return;
        levelCounts.merge(level.toUpperCase(), 1, Integer::sum);
    }

    @Override
    public Object getResult() {
        return new LinkedHashMap<>(levelCounts);
    }
}
