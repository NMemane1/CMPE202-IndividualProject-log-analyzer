package com.logparser;

import com.logparser.aggregator.ApmAggregator;
import com.logparser.model.LogEntry;
import com.logparser.parser.LogLineParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("unchecked")
class ApmAggregatorTest {

    private LogLineParser parser;
    private ApmAggregator aggregator;

    @BeforeEach
    void setUp() {
        parser     = new LogLineParser();
        aggregator = new ApmAggregator();
    }

    @Test
    void computesStatsForSingleMetric() {
        accept("metric=cpu_usage_percent value=72");
        accept("metric=cpu_usage_percent value=65");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        Map<String, Object> cpu = result.get("cpu_usage_percent");

        assertNotNull(cpu);
        assertEquals(65L, cpu.get("minimum"));
        assertEquals(72L, cpu.get("max"));
        assertEquals(68.5, ((Number) cpu.get("median")).doubleValue(), 0.001);
        assertEquals(68.5, ((Number) cpu.get("average")).doubleValue(), 0.001);
    }

    @Test
    void computesMedianForOddCount() {
        accept("metric=cpu_usage_percent value=60");
        accept("metric=cpu_usage_percent value=70");
        accept("metric=cpu_usage_percent value=80");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        assertEquals(70L, result.get("cpu_usage_percent").get("median"));
    }

    @Test
    void handlesMultipleMetrics() {
        accept("metric=cpu_usage_percent value=72");
        accept("metric=memory_usage_percent value=85");

        Map<String, Map<String, Object>> result = (Map<String, Map<String, Object>>) aggregator.getResult();
        assertTrue(result.containsKey("cpu_usage_percent"));
        assertTrue(result.containsKey("memory_usage_percent"));
    }

    @Test
    void returnsEmptyMapWhenNoLogsIngested() {
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    @Test
    void ignoresEntryWithMissingValue() {
        accept("metric=cpu_usage_percent");  // no value key
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    @Test
    void ignoresEntryWithCorruptValue() {
        accept("metric=cpu_usage_percent value=NOT_A_NUMBER");
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    // helper
    private void accept(String line) {
        aggregator.accept(parser.parse(line));
    }
}
