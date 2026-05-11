package com.logparser;

import com.logparser.aggregator.ApplicationAggregator;
import com.logparser.model.LogEntry;
import com.logparser.parser.LogLineParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("unchecked")
class ApplicationAggregatorTest {

    private LogLineParser        parser;
    private ApplicationAggregator aggregator;

    @BeforeEach
    void setUp() {
        parser     = new LogLineParser();
        aggregator = new ApplicationAggregator();
    }

    @Test
    void countsLogsByLevel() {
        accept("level=INFO message=\"msg1\"");
        accept("level=INFO message=\"msg2\"");
        accept("level=ERROR message=\"err1\"");
        accept("level=WARNING message=\"warn1\"");

        Map<String, Integer> result = (Map<String, Integer>) aggregator.getResult();
        assertEquals(2, result.get("INFO"));
        assertEquals(1, result.get("ERROR"));
        assertEquals(1, result.get("WARNING"));
    }

    @Test
    void isCaseInsensitiveForLevel() {
        accept("level=info message=\"msg\"");
        accept("level=INFO message=\"msg\"");

        Map<String, Integer> result = (Map<String, Integer>) aggregator.getResult();
        assertEquals(2, result.get("INFO"));
    }

    @Test
    void returnsEmptyMapWhenNoLogsIngested() {
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    @Test
    void ignoresEntryWithNoLevelKey() {
        accept("message=\"No level here\"");
        Map<?, ?> result = (Map<?, ?>) aggregator.getResult();
        assertTrue(result.isEmpty());
    }

    @Test
    void handlesDebugLevel() {
        accept("level=DEBUG message=\"Retrying\"");
        Map<String, Integer> result = (Map<String, Integer>) aggregator.getResult();
        assertEquals(1, result.get("DEBUG"));
    }

    // helper
    private void accept(String line) {
        aggregator.accept(parser.parse(line));
    }
}
