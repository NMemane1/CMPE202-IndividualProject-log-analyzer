package com.logparser;

import com.logparser.aggregator.RequestAggregator;
import com.logparser.model.LogEntry;
import com.logparser.parser.LogLineParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("unchecked")
class RequestAggregatorTest {

    private LogLineParser     parser;
    private RequestAggregator aggregator;

    @BeforeEach
    void setUp() {
        parser     = new LogLineParser();
        aggregator = new RequestAggregator();
    }

    @Test
    void computesResponseTimeStats() {
        accept("request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200");
        accept("request_method=GET  request_url=\"/api/update\" response_status=200 response_time_ms=100");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        Map<String, Object> route  = result.get("/api/update");
        Map<String, Object> times  = (Map<String, Object>) route.get("response_times");

        assertEquals(100L, times.get("min"));
        assertEquals(200L, times.get("max"));
    }

    @Test
    void computesStatusCodeBuckets() {
        accept("request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100");
        accept("request_method=GET request_url=\"/api/status\" response_status=404 response_time_ms=50");
        accept("request_method=GET request_url=\"/api/status\" response_status=500 response_time_ms=300");

        Map<String, Map<String, Object>> result   = (Map<String, Map<String, Object>>) aggregator.getResult();
        Map<String, Object>              route     = result.get("/api/status");
        Map<String, Integer>             statuses  = (Map<String, Integer>) route.get("status_codes");

        assertEquals(1, statuses.get("2XX"));
        assertEquals(1, statuses.get("4XX"));
        assertEquals(1, statuses.get("5XX"));
    }

    @Test
    void tracksMultipleRoutesSeparately() {
        accept("request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100");
        accept("request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        assertTrue(result.containsKey("/api/status"));
        assertTrue(result.containsKey("/api/update"));
    }

    @Test
    void computes95thPercentileForSingleEntry() {
        accept("request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        Map<String, Object> times = (Map<String, Object>) result.get("/api/status").get("response_times");
        assertEquals(100L, times.get("95_percentile"));
    }

    @Test
    void bucketInitialisedToZeroForUnseenCodes() {
        accept("request_method=GET request_url=\"/api/ok\" response_status=200 response_time_ms=50");

        Map<String, Map<String, Object>> result  = (Map<String, Map<String, Object>>) aggregator.getResult();
        Map<String, Integer>             statuses = (Map<String, Integer>) result.get("/api/ok").get("status_codes");

        assertEquals(1, statuses.get("2XX"));
        assertEquals(0, statuses.get("4XX"));
        assertEquals(0, statuses.get("5XX"));
    }

    @Test
    void returnsEmptyMapWhenNoLogsIngested() {
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    // helper
    private void accept(String line) {
        aggregator.accept(parser.parse(line));
    }
}
