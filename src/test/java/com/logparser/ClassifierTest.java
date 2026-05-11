package com.logparser;

import com.logparser.classifier.*;
import com.logparser.model.LogEntry;
import com.logparser.model.LogType;
import com.logparser.parser.LogLineParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClassifierTest {

    private LogLineParser parser;
    private ClassificationRouter router;

    @BeforeEach
    void setUp() {
        parser = new LogLineParser();
        router = new ClassificationRouter(List.of(
                new ApmLogClassifier(),
                new ApplicationLogClassifier(),
                new RequestLogClassifier()
        ));
    }

    // ---- APM ---------------------------------------------------------------

    @Test
    void classifiesApmLog() {
        LogEntry entry = parser.parse("timestamp=2024-02-24T16:22:15Z metric=cpu_usage_percent host=webserver1 value=72");
        assertEquals(LogType.APM, router.classify(entry));
    }

    @Test
    void apmRequiresBothMetricAndValue() {
        LogEntry missingValue  = parser.parse("metric=cpu_usage_percent host=webserver1");
        LogEntry missingMetric = parser.parse("value=72 host=webserver1");
        assertNotEquals(LogType.APM, router.classify(missingValue));
        assertNotEquals(LogType.APM, router.classify(missingMetric));
    }

    // ---- APPLICATION -------------------------------------------------------

    @Test
    void classifiesApplicationLog() {
        LogEntry entry = parser.parse("timestamp=2024-02-24T16:22:20Z level=INFO message=\"Scheduled maintenance\" host=webserver1");
        assertEquals(LogType.APPLICATION, router.classify(entry));
    }

    @Test
    void applicationRequiresBothLevelAndMessage() {
        LogEntry missingLevel   = parser.parse("message=\"some msg\" host=webserver1");
        LogEntry missingMessage = parser.parse("level=ERROR host=webserver1");
        assertNotEquals(LogType.APPLICATION, router.classify(missingLevel));
        assertNotEquals(LogType.APPLICATION, router.classify(missingMessage));
    }

    // ---- REQUEST -----------------------------------------------------------

    @Test
    void classifiesRequestLog() {
        LogEntry entry = parser.parse(
                "timestamp=2024-02-24T16:22:25Z request_method=POST request_url=\"/api/update\" " +
                "response_status=202 response_time_ms=200 host=webserver1");
        assertEquals(LogType.REQUEST, router.classify(entry));
    }

    @Test
    void requestRequiresAllFourFields() {
        LogEntry missing = parser.parse("request_method=GET request_url=\"/api/status\" response_status=200");
        assertNotEquals(LogType.REQUEST, router.classify(missing));
    }

    // ---- UNKNOWN -----------------------------------------------------------

    @Test
    void returnsUnknownForGibberish() {
        LogEntry entry = parser.parse("foo=bar baz=qux");
        assertEquals(LogType.UNKNOWN, router.classify(entry));
    }

    @Test
    void returnsUnknownForBlankLine() {
        LogEntry entry = parser.parse("");
        assertEquals(LogType.UNKNOWN, router.classify(entry));
    }
}
