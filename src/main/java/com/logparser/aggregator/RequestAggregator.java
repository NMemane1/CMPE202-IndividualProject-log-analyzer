package com.logparser.aggregator;

import com.logparser.model.LogEntry;

import java.util.*;

/**
 * Aggregates Request log entries per API route.
 *
 * Per route, tracks:
 *   - response times → min, max, 95th percentile
 *   - status code counts → bucketed as 2XX, 4XX, 5XX (and others)
 *
 * Output structure:
 * {
 *   "/api/update": {
 *     "response_times": { "min": 200, "95_percentile": 200, "max": 200 },
 *     "status_codes":   { "2XX": 1, "4XX": 0, "5XX": 0 }
 *   },
 *   ...
 * }
 */
public class RequestAggregator implements LogAggregator {

    private static final List<String> STATUS_BUCKETS = List.of("2XX", "4XX", "5XX");

    // route → list of response times (ms)
    private final Map<String, List<Double>> routeResponseTimes = new LinkedHashMap<>();
    // route → bucket → count
    private final Map<String, Map<String, Integer>> routeStatusCounts = new LinkedHashMap<>();

    @Override
    public void accept(LogEntry entry) {
        String url        = entry.get("request_url");
        String rawStatus  = entry.get("response_status");
        String rawTime    = entry.get("response_time_ms");

        if (url == null || rawStatus == null || rawTime == null) return;

        // Initialize route structures lazily
        routeResponseTimes.computeIfAbsent(url, k -> new ArrayList<>());
        routeStatusCounts.computeIfAbsent(url, k -> initBuckets());

        // Response time
        try {
            double time = Double.parseDouble(rawTime);
            routeResponseTimes.get(url).add(time);
        } catch (NumberFormatException ignored) { /* skip corrupt */ }

        // Status code bucketing
        try {
            int status = Integer.parseInt(rawStatus);
            String bucket = resolveBucket(status);
            if (bucket != null) {
                routeStatusCounts.get(url).merge(bucket, 1, Integer::sum);
            }
        } catch (NumberFormatException ignored) { /* skip corrupt */ }
    }

    @Override
    public Object getResult() {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();

        for (String route : routeResponseTimes.keySet()) {
            List<Double> times = new ArrayList<>(routeResponseTimes.get(route));
            Collections.sort(times);

            Map<String, Object> responseTimes = new LinkedHashMap<>();
            if (!times.isEmpty()) {
                responseTimes.put("min",            formatNumber(times.get(0)));
                responseTimes.put("95_percentile",  formatNumber(computePercentile(times, 95)));
                responseTimes.put("max",            formatNumber(times.get(times.size() - 1)));
            } else {
                responseTimes.put("min",           0);
                responseTimes.put("95_percentile", 0);
                responseTimes.put("max",           0);
            }

            Map<String, Object> routeEntry = new LinkedHashMap<>();
            routeEntry.put("response_times", responseTimes);
            routeEntry.put("status_codes",   routeStatusCounts.get(route));

            result.put(route, routeEntry);
        }
        return result;
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Nearest-rank method for percentile calculation. */
    private double computePercentile(List<Double> sortedValues, int percentile) {
        if (sortedValues.size() == 1) return sortedValues.get(0);
        double rank  = (percentile / 100.0) * (sortedValues.size() - 1);
        int    lower = (int) Math.floor(rank);
        int    upper = (int) Math.ceil(rank);
        if (lower == upper) return sortedValues.get(lower);
        // linear interpolation
        double fraction = rank - lower;
        return sortedValues.get(lower) * (1 - fraction) + sortedValues.get(upper) * fraction;
    }

    private String resolveBucket(int statusCode) {
        if (statusCode >= 200 && statusCode < 300) return "2XX";
        if (statusCode >= 400 && statusCode < 500) return "4XX";
        if (statusCode >= 500 && statusCode < 600) return "5XX";
        return null; // 1xx, 3xx — not bucketed per spec
    }

    private Map<String, Integer> initBuckets() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String b : STATUS_BUCKETS) m.put(b, 0);
        return m;
    }

    private Number formatNumber(double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return (long) d;
        }
        return Math.round(d * 100.0) / 100.0;
    }
}
