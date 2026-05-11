package com.logparser.aggregator;

import com.logparser.model.LogEntry;

import java.util.*;

/**
 * Aggregates APM log entries.
 *
 * For each unique metric name, collects all numeric values and computes:
 * minimum, median, average, and maximum.
 *
 * Output structure (ready for Jackson):
 * {
 *   "cpu_usage_percent": { "minimum": 65.0, "median": 68.5, "average": 68.5, "max": 72.0 },
 *   ...
 * }
 */
public class ApmAggregator implements LogAggregator {

    // metric name → list of raw double values
    private final Map<String, List<Double>> metricValues = new LinkedHashMap<>();

    @Override
    public void accept(LogEntry entry) {
        String metric = entry.get("metric");
        String rawValue = entry.get("value");
        if (metric == null || rawValue == null) return;

        try {
            double value = Double.parseDouble(rawValue);
            metricValues.computeIfAbsent(metric, k -> new ArrayList<>()).add(value);
        } catch (NumberFormatException ignored) {
            // corrupt value — skip
        }
    }

    @Override
    public Object getResult() {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();

        for (Map.Entry<String, List<Double>> entry : metricValues.entrySet()) {
            List<Double> values = new ArrayList<>(entry.getValue());
            Collections.sort(values);

            double min    = values.get(0);
            double max    = values.get(values.size() - 1);
            double avg    = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double median = computeMedian(values);

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("minimum", formatNumber(min));
            stats.put("median",  formatNumber(median));
            stats.put("average", formatNumber(avg));
            stats.put("max",     formatNumber(max));

            result.put(entry.getKey(), stats);
        }
        return result;
    }

    private double computeMedian(List<Double> sortedValues) {
        int size = sortedValues.size();
        if (size % 2 == 1) {
            return sortedValues.get(size / 2);
        } else {
            return (sortedValues.get(size / 2 - 1) + sortedValues.get(size / 2)) / 2.0;
        }
    }

    /**
     * Return an integer if the value has no fractional part, else a double.
     * This keeps JSON output clean: 72 instead of 72.0.
     */
    private Number formatNumber(double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return (long) d;
        }
        // round to 4 decimal places to avoid floating-point noise
        return Math.round(d * 10000.0) / 10000.0;
    }
}
