package com.logparser;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration test using the exact sample log from the assignment spec.
 */
@SuppressWarnings("unchecked")
class IntegrationTest {

    private static final String SAMPLE_LOG =
            "timestamp=2024-02-24T16:22:15Z metric=cpu_usage_percent host=webserver1 value=72\n" +
            "timestamp=2024-02-24T16:22:20Z level=INFO message=\"Scheduled maintenance starting\" host=webserver1\n" +
            "timestamp=2024-02-24T16:22:25Z request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200 host=webserver1\n" +
            "timestamp=2024-02-24T16:22:30Z metric=memory_usage_percent host=webserver1 value=85\n" +
            "timestamp=2024-02-24T16:22:35Z level=ERROR message=\"Update process failed\" error_code=5012 host=webserver1\n" +
            "timestamp=2024-02-24T16:22:40Z request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100 host=webserver1\n" +
            "timestamp=2024-02-24T16:22:45Z metric=disk_usage_percent mountpoint=/ host=webserver1 value=68\n" +
            "timestamp=2024-02-24T16:22:50Z level=DEBUG message=\"Retrying update process\" attempt=1 host=webserver1\n" +
            "timestamp=2024-02-24T16:22:55Z request_method=POST request_url=\"/api/retry\" response_status=503 response_time_ms=250 host=webserver1\n" +
            "timestamp=2024-02-24T16:23:00Z metric=network_bytes_in host=webserver1 interface=eth0 value=543210\n" +
            "timestamp=2024-02-24T16:23:05Z level=INFO message=\"Update process completed successfully\" host=webserver1\n" +
            "timestamp=2024-02-24T16:23:10Z request_method=GET request_url=\"/home\" response_status=404 response_time_ms=25 host=webserver1\n" +
            "timestamp=2024-02-24T16:23:15Z metric=network_bytes_out host=webserver1 interface=eth0 value=123456\n" +
            "timestamp=2024-02-24T16:23:20Z level=WARNING message=\"High memory usage detected\" host=webserver1\n" +
            "timestamp=2024-02-24T16:23:25Z request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=150 host=webserver1\n" +
            "timestamp=2024-02-24T16:23:30Z metric=cpu_usage_percent host=webserver2 value=65\n" +
            "timestamp=2024-02-24T16:23:35Z level=ERROR message=\"Database connection timeout\" host=webserver2\n" +
            "timestamp=2024-02-24T16:23:40Z request_method=POST request_url=\"/api/status\" response_status=500 response_time_ms=300 host=webserver2\n" +
            "timestamp=2024-02-24T16:23:45Z metric=memory_usage_percent host=webserver2 value=90\n" +
            "timestamp=2024-02-24T16:23:50Z level=INFO message=\"New user registered\" user_id=789 host=webserver2\n" +
            "timestamp=2024-02-24T16:23:55Z request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=180 host=webserver2\n";

    @TempDir
    Path tempDir;

    private Path inputFile;
    private LogParserService service;
    private ObjectMapper     mapper;

    @BeforeEach
    void setUp() throws Exception {
        inputFile = tempDir.resolve("input.txt");
        Files.writeString(inputFile, SAMPLE_LOG);
        service = new LogParserService();
        mapper  = new ObjectMapper();
    }

    // ---- APM ---------------------------------------------------------------

    @Test
    void apmOutputContainsCpuMetric() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> apm = mapper.readValue(new File(tempDir.toFile(), "apm.json"), Map.class);
        assertTrue(apm.containsKey("cpu_usage_percent"), "APM must contain cpu_usage_percent");
    }

    @Test
    void apmCpuHasCorrectMinMax() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> apm = mapper.readValue(new File(tempDir.toFile(), "apm.json"), Map.class);
        Map<String, Number> cpu = (Map<String, Number>) apm.get("cpu_usage_percent");
        assertEquals(65, cpu.get("minimum").intValue());
        assertEquals(72, cpu.get("max").intValue());
    }

    @Test
    void apmContainsAllFiveMetrics() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> apm = mapper.readValue(new File(tempDir.toFile(), "apm.json"), Map.class);
        assertTrue(apm.containsKey("cpu_usage_percent"));
        assertTrue(apm.containsKey("memory_usage_percent"));
        assertTrue(apm.containsKey("disk_usage_percent"));
        assertTrue(apm.containsKey("network_bytes_in"));
        assertTrue(apm.containsKey("network_bytes_out"));
    }

    // ---- APPLICATION -------------------------------------------------------

    @Test
    void applicationOutputHasCorrectCounts() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, Integer> app = mapper.readValue(
                new File(tempDir.toFile(), "application.json"), Map.class);
        assertEquals(3, app.get("INFO"));
        assertEquals(2, app.get("ERROR"));
        assertEquals(1, app.get("DEBUG"));
        assertEquals(1, app.get("WARNING"));
    }

    // ---- REQUEST -----------------------------------------------------------

    @Test
    void requestOutputContainsApiStatusRoute() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> req = mapper.readValue(new File(tempDir.toFile(), "request.json"), Map.class);
        assertTrue(req.containsKey("/api/status"));
    }

    @Test
    void requestApiStatusHasCorrectMinMax() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> req   = mapper.readValue(new File(tempDir.toFile(), "request.json"), Map.class);
        Map<String, ?> route = (Map<String, ?>) req.get("/api/status");
        Map<String, Number> times = (Map<String, Number>) route.get("response_times");
        assertEquals(100, times.get("min").intValue());
        assertEquals(300, times.get("max").intValue());
    }

    @Test
    void requestApiStatusStatusCodeBuckets() throws Exception {
        service.process(inputFile.toString(), tempDir.toString());
        Map<String, ?> req     = mapper.readValue(new File(tempDir.toFile(), "request.json"), Map.class);
        Map<String, ?> route   = (Map<String, ?>) req.get("/api/status");
        Map<String, Integer> statuses = (Map<String, Integer>) route.get("status_codes");
        // 200 (webserver1), 200 (webserver1), 200 (webserver2) = 3 × 2XX
        // 500 (webserver2) = 1 × 5XX
        assertEquals(3, statuses.get("2XX"));
        assertEquals(0, statuses.get("4XX"));
        assertEquals(1, statuses.get("5XX"));
    }

    @Test
    void allThreeOutputFilesAlwaysCreated() throws Exception {
        // Even with a completely empty input file, all three JSON files must exist
        Path emptyInput = tempDir.resolve("empty.txt");
        Files.writeString(emptyInput, "");
        service.process(emptyInput.toString(), tempDir.toString());

        assertTrue(new File(tempDir.toFile(), "apm.json").exists());
        assertTrue(new File(tempDir.toFile(), "application.json").exists());
        assertTrue(new File(tempDir.toFile(), "request.json").exists());
    }

    @Test
    void corruptLinesAreIgnoredGracefully() throws Exception {
        Path corrupt = tempDir.resolve("corrupt.txt");
        Files.writeString(corrupt,
                "THIS IS GARBAGE\n" +
                "!!!=====????\n" +
                "metric=cpu_usage_percent value=50\n" +   // valid
                "level=INFO message=\"ok\"\n");            // valid
        service.process(corrupt.toString(), tempDir.toString());

        Map<String, ?> apm = mapper.readValue(new File(tempDir.toFile(), "apm.json"), Map.class);
        Map<String, ?> app = mapper.readValue(new File(tempDir.toFile(), "application.json"), Map.class);
        assertTrue(apm.containsKey("cpu_usage_percent"));
        assertTrue(app.containsKey("INFO"));
    }

    // ---- CLI ---------------------------------------------------------------

    @Test
    void mainParsesFileArgument() {
        assertEquals("input.txt", Main.parseFileArgument(new String[]{"--file", "input.txt"}));
    }

    @Test
    void mainReturnsNullWhenFileMissing() {
        assertNull(Main.parseFileArgument(new String[]{}));
        assertNull(Main.parseFileArgument(new String[]{"--file"}));  // no value
    }
}
