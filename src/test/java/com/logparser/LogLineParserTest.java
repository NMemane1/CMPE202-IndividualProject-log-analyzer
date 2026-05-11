package com.logparser;

import com.logparser.model.LogEntry;
import com.logparser.parser.LogLineParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogLineParserTest {

    private LogLineParser parser;

    @BeforeEach
    void setUp() {
        parser = new LogLineParser();
    }

    @Test
    void parsesSimpleKeyValuePairs() {
        LogEntry entry = parser.parse("timestamp=2024-02-24T16:22:15Z metric=cpu_usage_percent value=72");
        assertEquals("2024-02-24T16:22:15Z", entry.get("timestamp"));
        assertEquals("cpu_usage_percent",    entry.get("metric"));
        assertEquals("72",                   entry.get("value"));
    }

    @Test
    void parsesQuotedValues() {
        LogEntry entry = parser.parse("level=INFO message=\"Scheduled maintenance starting\" host=webserver1");
        assertEquals("INFO",                          entry.get("level"));
        assertEquals("Scheduled maintenance starting", entry.get("message"));
        assertEquals("webserver1",                    entry.get("host"));
    }

    @Test
    void returnsEmptyEntryForBlankLine() {
        LogEntry entry = parser.parse("   ");
        assertFalse(entry.hasKey("metric"));
        assertFalse(entry.hasKey("level"));
    }

    @Test
    void returnsEmptyEntryForNullLine() {
        LogEntry entry = parser.parse(null);
        assertFalse(entry.hasKey("metric"));
    }

    @Test
    void parsesRequestLogLine() {
        LogEntry entry = parser.parse(
                "timestamp=2024-02-24T16:22:25Z request_method=POST request_url=\"/api/update\" " +
                "response_status=202 response_time_ms=200 host=webserver1");
        assertEquals("POST",        entry.get("request_method"));
        assertEquals("/api/update", entry.get("request_url"));
        assertEquals("202",         entry.get("response_status"));
        assertEquals("200",         entry.get("response_time_ms"));
    }

    @Test
    void parsesConcatenatedFields() {
        LogEntry entry = parser.parse("a=1 b=2 c=3");
        assertEquals("1", entry.get("a"));
        assertEquals("2", entry.get("b"));
        assertEquals("3", entry.get("c"));
    }
}
