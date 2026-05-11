package com.logparser;

import com.logparser.aggregator.*;
import com.logparser.classifier.*;
import com.logparser.model.*;
import com.logparser.parser.LogLineParser;
import com.logparser.writer.JsonWriter;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Self-contained test suite — zero external dependencies.
 * Each test method returns true (pass) or throws AssertionError (fail).
 */
public class TestRunner {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=".repeat(60));
        System.out.println("  CMPE 202 Log Parser — Test Suite");
        System.out.println("=".repeat(60));

        // ── LogLineParser ────────────────────────────────────────────
        section("LogLineParser");
        run("parsesSimpleKeyValuePairs",    TestRunner::parsesSimpleKeyValuePairs);
        run("parsesQuotedValues",           TestRunner::parsesQuotedValues);
        run("returnsEmptyForBlankLine",     TestRunner::returnsEmptyForBlankLine);
        run("returnsEmptyForNullLine",      TestRunner::returnsEmptyForNullLine);
        run("parsesRequestLogLine",         TestRunner::parsesRequestLogLine);

        // ── Classifiers ──────────────────────────────────────────────
        section("Classifiers");
        run("classifiesApmLog",                TestRunner::classifiesApmLog);
        run("apmRequiresBothMetricAndValue",   TestRunner::apmRequiresBothMetricAndValue);
        run("classifiesApplicationLog",        TestRunner::classifiesApplicationLog);
        run("applicationRequiresLevelAndMsg",  TestRunner::applicationRequiresLevelAndMsg);
        run("classifiesRequestLog",            TestRunner::classifiesRequestLog);
        run("returnsUnknownForGibberish",      TestRunner::returnsUnknownForGibberish);
        run("returnsUnknownForBlankLine",      TestRunner::returnsUnknownForBlankLine);

        // ── ApmAggregator ────────────────────────────────────────────
        section("ApmAggregator");
        run("computesStatsForSingleMetric",  TestRunner::computesStatsForSingleMetric);
        run("computesMedianForOddCount",     TestRunner::computesMedianForOddCount);
        run("handlesMultipleMetrics",        TestRunner::handlesMultipleMetrics);
        run("apmEmptyWhenNoLogs",            TestRunner::apmEmptyWhenNoLogs);
        run("apmIgnoresMissingValue",        TestRunner::apmIgnoresMissingValue);
        run("apmIgnoresCorruptValue",        TestRunner::apmIgnoresCorruptValue);

        // ── ApplicationAggregator ─────────────────────────────────────
        section("ApplicationAggregator");
        run("countsLogsByLevel",             TestRunner::countsLogsByLevel);
        run("isCaseInsensitiveForLevel",     TestRunner::isCaseInsensitiveForLevel);
        run("appEmptyWhenNoLogs",            TestRunner::appEmptyWhenNoLogs);
        run("ignoresEntryWithNoLevelKey",    TestRunner::ignoresEntryWithNoLevelKey);

        // ── RequestAggregator ─────────────────────────────────────────
        section("RequestAggregator");
        run("computesResponseTimeStats",     TestRunner::computesResponseTimeStats);
        run("computesStatusCodeBuckets",     TestRunner::computesStatusCodeBuckets);
        run("tracksMultipleRoutes",          TestRunner::tracksMultipleRoutes);
        run("bucketsInitialisedToZero",      TestRunner::bucketsInitialisedToZero);
        run("requestEmptyWhenNoLogs",        TestRunner::requestEmptyWhenNoLogs);

        // ── Integration ───────────────────────────────────────────────
        section("Integration");
        run("allThreeFilesCreated",          TestRunner::allThreeFilesCreated);
        run("apmCpuMinMax",                  TestRunner::apmCpuMinMax);
        run("apmFiveMetrics",                TestRunner::apmFiveMetrics);
        run("applicationLevelCounts",        TestRunner::applicationLevelCounts);
        run("requestApiStatusRoute",         TestRunner::requestApiStatusRoute);
        run("requestStatusCodeBuckets",      TestRunner::requestStatusCodeBuckets);
        run("corruptLinesIgnored",           TestRunner::corruptLinesIgnored);
        run("emptyInputAllFilesCreated",     TestRunner::emptyInputAllFilesCreated);

        // ── CLI ───────────────────────────────────────────────────────
        section("CLI");
        run("mainParsesFileArg",             TestRunner::mainParsesFileArg);
        run("mainReturnsNullWhenMissing",    TestRunner::mainReturnsNullWhenMissing);

        // ── Summary ───────────────────────────────────────────────────
        System.out.println();
        System.out.println("=".repeat(60));
        System.out.printf("  Results: %d PASSED  |  %d FAILED%n", passed, failed);
        System.out.println("=".repeat(60));
        System.exit(failed > 0 ? 1 : 0);
    }

    // ═══════════════════════════════════════════════════════════════════
    // Test infrastructure
    // ═══════════════════════════════════════════════════════════════════

    @FunctionalInterface interface Test { void run() throws Exception; }

    static void run(String name, Test t) {
        try {
            t.run();
            System.out.printf("  ✓ %s%n", name);
            passed++;
        } catch (AssertionError | Exception e) {
            System.out.printf("  ✗ %s  →  %s%n", name, e.getMessage());
            failed++;
        }
    }

    static void section(String title) {
        System.out.printf("%n── %s %s%n", title, "─".repeat(Math.max(0, 54 - title.length())));
    }

    static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError(msg + "  expected=" + expected + "  actual=" + actual);
    }
    static void assertTrue(boolean cond, String msg)  { if (!cond) throw new AssertionError(msg); }
    static void assertFalse(boolean cond, String msg) { assertTrue(!cond, msg); }
    static void assertNull(Object o, String msg)      { if (o != null) throw new AssertionError(msg + " (not null)"); }
    static void assertNotNull(Object o, String msg)   { if (o == null) throw new AssertionError(msg + " (null)"); }
    static void assertContains(Map<?,?> m, Object k)  { assertTrue(m.containsKey(k), "Map missing key: " + k); }

    // Shared parser / router
    static LogLineParser P = new LogLineParser();
    static ClassificationRouter ROUTER = new ClassificationRouter(List.of(
            new ApmLogClassifier(), new ApplicationLogClassifier(), new RequestLogClassifier()));

    static LogEntry parse(String line) { return P.parse(line); }
    static LogType classify(String line) { return ROUTER.classify(parse(line)); }

    // ═══════════════════════════════════════════════════════════════════
    // LogLineParser tests
    // ═══════════════════════════════════════════════════════════════════

    static void parsesSimpleKeyValuePairs() {
        LogEntry e = parse("timestamp=2024-02-24T16:22:15Z metric=cpu_usage_percent value=72");
        assertEquals("2024-02-24T16:22:15Z", e.get("timestamp"), "timestamp");
        assertEquals("cpu_usage_percent",    e.get("metric"),    "metric");
        assertEquals("72",                   e.get("value"),     "value");
    }

    static void parsesQuotedValues() {
        LogEntry e = parse("level=INFO message=\"Scheduled maintenance starting\" host=webserver1");
        assertEquals("INFO",                           e.get("level"),   "level");
        assertEquals("Scheduled maintenance starting", e.get("message"), "message");
        assertEquals("webserver1",                     e.get("host"),    "host");
    }

    static void returnsEmptyForBlankLine() {
        LogEntry e = parse("   ");
        assertFalse(e.hasKey("metric"),  "should have no metric");
        assertFalse(e.hasKey("level"),   "should have no level");
    }

    static void returnsEmptyForNullLine() {
        LogEntry e = parse(null);
        assertFalse(e.hasKey("metric"), "null line should give empty entry");
    }

    static void parsesRequestLogLine() {
        LogEntry e = parse("request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200");
        assertEquals("POST",        e.get("request_method"),  "method");
        assertEquals("/api/update", e.get("request_url"),     "url");
        assertEquals("202",         e.get("response_status"), "status");
        assertEquals("200",         e.get("response_time_ms"),"time");
    }

    // ═══════════════════════════════════════════════════════════════════
    // Classifier tests
    // ═══════════════════════════════════════════════════════════════════

    static void classifiesApmLog() {
        assertEquals(LogType.APM, classify("metric=cpu_usage_percent value=72"), "APM type");
    }

    static void apmRequiresBothMetricAndValue() {
        assertTrue(classify("metric=cpu_usage_percent") != LogType.APM, "missing value");
        assertTrue(classify("value=72") != LogType.APM, "missing metric");
    }

    static void classifiesApplicationLog() {
        assertEquals(LogType.APPLICATION, classify("level=INFO message=\"hi\""), "APP type");
    }

    static void applicationRequiresLevelAndMsg() {
        assertTrue(classify("message=\"msg\"") != LogType.APPLICATION, "missing level");
        assertTrue(classify("level=ERROR") != LogType.APPLICATION, "missing message");
    }

    static void classifiesRequestLog() {
        assertEquals(LogType.REQUEST,
                classify("request_method=GET request_url=\"/api/s\" response_status=200 response_time_ms=50"),
                "REQUEST type");
    }

    static void returnsUnknownForGibberish() {
        assertEquals(LogType.UNKNOWN, classify("foo=bar baz=qux"), "UNKNOWN");
    }

    static void returnsUnknownForBlankLine() {
        assertEquals(LogType.UNKNOWN, classify(""), "UNKNOWN blank");
    }

    // ═══════════════════════════════════════════════════════════════════
    // ApmAggregator tests
    // ═══════════════════════════════════════════════════════════════════

    @SuppressWarnings("unchecked")
    static void computesStatsForSingleMetric() {
        ApmAggregator agg = new ApmAggregator();
        agg.accept(parse("metric=cpu_usage_percent value=72"));
        agg.accept(parse("metric=cpu_usage_percent value=65"));
        Map<String, Map<String,Object>> r = (Map<String,Map<String,Object>>) agg.getResult();
        Map<String,Object> cpu = r.get("cpu_usage_percent");
        assertNotNull(cpu, "cpu_usage_percent key");
        assertEquals(65L, ((Number)cpu.get("minimum")).longValue(), "min");
        assertEquals(72L, ((Number)cpu.get("max")).longValue(), "max");
        double median = ((Number)cpu.get("median")).doubleValue();
        assertTrue(Math.abs(median - 68.5) < 0.01, "median should be 68.5, got " + median);
        double avg = ((Number)cpu.get("average")).doubleValue();
        assertTrue(Math.abs(avg - 68.5) < 0.01, "average should be 68.5, got " + avg);
    }

    @SuppressWarnings("unchecked")
    static void computesMedianForOddCount() {
        ApmAggregator agg = new ApmAggregator();
        agg.accept(parse("metric=cpu_usage_percent value=60"));
        agg.accept(parse("metric=cpu_usage_percent value=70"));
        agg.accept(parse("metric=cpu_usage_percent value=80"));
        Map<String,Map<String,Object>> r = (Map<String,Map<String,Object>>) agg.getResult();
        assertEquals(70L, ((Number)r.get("cpu_usage_percent").get("median")).longValue(), "odd median");
    }

    @SuppressWarnings("unchecked")
    static void handlesMultipleMetrics() {
        ApmAggregator agg = new ApmAggregator();
        agg.accept(parse("metric=cpu_usage_percent value=72"));
        agg.accept(parse("metric=memory_usage_percent value=85"));
        Map<?,?> r = (Map<?,?>) agg.getResult();
        assertContains(r, "cpu_usage_percent");
        assertContains(r, "memory_usage_percent");
    }

    @SuppressWarnings("unchecked")
    static void apmEmptyWhenNoLogs() {
        assertTrue(((Map<?,?>)new ApmAggregator().getResult()).isEmpty(), "should be empty");
    }

    @SuppressWarnings("unchecked")
    static void apmIgnoresMissingValue() {
        ApmAggregator agg = new ApmAggregator();
        agg.accept(parse("metric=cpu_usage_percent"));
        assertTrue(((Map<?,?>)agg.getResult()).isEmpty(), "no value → empty");
    }

    @SuppressWarnings("unchecked")
    static void apmIgnoresCorruptValue() {
        ApmAggregator agg = new ApmAggregator();
        agg.accept(parse("metric=cpu_usage_percent value=NOT_A_NUMBER"));
        assertTrue(((Map<?,?>)agg.getResult()).isEmpty(), "bad value → empty");
    }

    // ═══════════════════════════════════════════════════════════════════
    // ApplicationAggregator tests
    // ═══════════════════════════════════════════════════════════════════

    @SuppressWarnings("unchecked")
    static void countsLogsByLevel() {
        ApplicationAggregator agg = new ApplicationAggregator();
        agg.accept(parse("level=INFO message=\"a\"")); agg.accept(parse("level=INFO message=\"b\""));
        agg.accept(parse("level=ERROR message=\"e\"")); agg.accept(parse("level=WARNING message=\"w\""));
        Map<String,Integer> r = (Map<String,Integer>) agg.getResult();
        assertEquals(2, r.get("INFO"),    "INFO count");
        assertEquals(1, r.get("ERROR"),   "ERROR count");
        assertEquals(1, r.get("WARNING"), "WARNING count");
    }

    @SuppressWarnings("unchecked")
    static void isCaseInsensitiveForLevel() {
        ApplicationAggregator agg = new ApplicationAggregator();
        agg.accept(parse("level=info message=\"a\"")); agg.accept(parse("level=INFO message=\"b\""));
        Map<String,Integer> r = (Map<String,Integer>) agg.getResult();
        assertEquals(2, r.get("INFO"), "case insensitive INFO");
    }

    @SuppressWarnings("unchecked")
    static void appEmptyWhenNoLogs() {
        assertTrue(((Map<?,?>)new ApplicationAggregator().getResult()).isEmpty(), "empty");
    }

    @SuppressWarnings("unchecked")
    static void ignoresEntryWithNoLevelKey() {
        ApplicationAggregator agg = new ApplicationAggregator();
        agg.accept(parse("message=\"No level here\""));
        assertTrue(((Map<?,?>)agg.getResult()).isEmpty(), "no level key → empty");
    }

    // ═══════════════════════════════════════════════════════════════════
    // RequestAggregator tests
    // ═══════════════════════════════════════════════════════════════════

    @SuppressWarnings("unchecked")
    static void computesResponseTimeStats() {
        RequestAggregator agg = new RequestAggregator();
        agg.accept(parse("request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200"));
        agg.accept(parse("request_method=GET  request_url=\"/api/update\" response_status=200 response_time_ms=100"));
        Map<String,?> r = (Map<String,?>) agg.getResult();
        Map<String,Object> times = (Map<String,Object>)((Map<String,Object>)r.get("/api/update")).get("response_times");
        assertEquals(100L, ((Number)times.get("min")).longValue(), "min");
        assertEquals(200L, ((Number)times.get("max")).longValue(), "max");
    }

    @SuppressWarnings("unchecked")
    static void computesStatusCodeBuckets() {
        RequestAggregator agg = new RequestAggregator();
        agg.accept(parse("request_method=GET request_url=\"/api/s\" response_status=200 response_time_ms=100"));
        agg.accept(parse("request_method=GET request_url=\"/api/s\" response_status=404 response_time_ms=50"));
        agg.accept(parse("request_method=GET request_url=\"/api/s\" response_status=500 response_time_ms=300"));
        Map<String,?> r   = (Map<String,?>) agg.getResult();
        Map<String,Integer> s = (Map<String,Integer>)((Map<String,Object>)r.get("/api/s")).get("status_codes");
        assertEquals(1, s.get("2XX"), "2XX"); assertEquals(1, s.get("4XX"), "4XX"); assertEquals(1, s.get("5XX"), "5XX");
    }

    @SuppressWarnings("unchecked")
    static void tracksMultipleRoutes() {
        RequestAggregator agg = new RequestAggregator();
        agg.accept(parse("request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100"));
        agg.accept(parse("request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200"));
        Map<String,?> r = (Map<String,?>) agg.getResult();
        assertContains(r, "/api/status"); assertContains(r, "/api/update");
    }

    @SuppressWarnings("unchecked")
    static void bucketsInitialisedToZero() {
        RequestAggregator agg = new RequestAggregator();
        agg.accept(parse("request_method=GET request_url=\"/api/ok\" response_status=200 response_time_ms=50"));
        Map<String,?> r = (Map<String,?>) agg.getResult();
        Map<String,Integer> s = (Map<String,Integer>)((Map<String,Object>)r.get("/api/ok")).get("status_codes");
        assertEquals(1, s.get("2XX"),"2XX"); assertEquals(0, s.get("4XX"),"4XX"); assertEquals(0, s.get("5XX"),"5XX");
    }

    @SuppressWarnings("unchecked")
    static void requestEmptyWhenNoLogs() {
        assertTrue(((Map<?,?>)new RequestAggregator().getResult()).isEmpty(), "empty");
    }

    // ═══════════════════════════════════════════════════════════════════
    // Integration tests (full pipeline with temp files)
    // ═══════════════════════════════════════════════════════════════════

    static final String SAMPLE_LOG =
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

    static Path makeTempDir() throws IOException {
        return Files.createTempDirectory("logparser_test_");
    }

    static void writeFile(Path dir, String name, String content) throws IOException {
        Files.writeString(dir.resolve(name), content);
    }

    @SuppressWarnings("unchecked")
    static Map<String,?> readJson(Path dir, String name) throws Exception {
        // Minimal JSON parser for tests: we'll just read and parse manually
        // Since we wrote the JSON ourselves, we can trust its structure
        // Use a simple trick: eval via javax.script if available, else hand-parse
        String json = Files.readString(dir.resolve(name));
        return parseJsonMap(json);
    }

    // Very minimal JSON map parser for test verification
    @SuppressWarnings("unchecked")
    static Map<String,?> parseJsonMap(String json) {
        // Delegate to our own parser for test purposes
        // We just need to check keys and values exist
        return new SimpleJsonParser(json).parseMap();
    }

    static void allThreeFilesCreated() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        assertTrue(Files.exists(dir.resolve("apm.json")),         "apm.json");
        assertTrue(Files.exists(dir.resolve("application.json")), "application.json");
        assertTrue(Files.exists(dir.resolve("request.json")),     "request.json");
    }

    @SuppressWarnings("unchecked")
    static void apmCpuMinMax() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        String json = Files.readString(dir.resolve("apm.json"));
        assertTrue(json.contains("\"cpu_usage_percent\""), "cpu_usage_percent key");
        assertTrue(json.contains("\"minimum\""), "minimum key");
        // cpu values: 72, 65 → min=65, max=72
        assertTrue(json.contains("65"), "min 65 in apm.json");
        assertTrue(json.contains("72"), "max 72 in apm.json");
    }

    static void apmFiveMetrics() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        String json = Files.readString(dir.resolve("apm.json"));
        assertTrue(json.contains("cpu_usage_percent"),    "cpu metric");
        assertTrue(json.contains("memory_usage_percent"), "mem metric");
        assertTrue(json.contains("disk_usage_percent"),   "disk metric");
        assertTrue(json.contains("network_bytes_in"),     "net_in metric");
        assertTrue(json.contains("network_bytes_out"),    "net_out metric");
    }

    static void applicationLevelCounts() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        String json = Files.readString(dir.resolve("application.json"));
        assertTrue(json.contains("\"INFO\""), "INFO level");
        assertTrue(json.contains("\"ERROR\""), "ERROR level");
        // 3 INFO, 2 ERROR, 1 DEBUG, 1 WARNING
        assertTrue(json.contains("3"), "INFO count 3");
        assertTrue(json.contains("2"), "ERROR count 2");
    }

    static void requestApiStatusRoute() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        String json = Files.readString(dir.resolve("request.json"));
        assertTrue(json.contains("\"/api/status\""), "/api/status route");
        assertTrue(json.contains("\"/api/update\""), "/api/update route");
    }

    static void requestStatusCodeBuckets() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "input.txt", SAMPLE_LOG);
        new LogParserService().process(dir.resolve("input.txt").toString(), dir.toString());
        String json = Files.readString(dir.resolve("request.json"));
        assertTrue(json.contains("\"2XX\""), "2XX bucket");
        assertTrue(json.contains("\"4XX\""), "4XX bucket");
        assertTrue(json.contains("\"5XX\""), "5XX bucket");
    }

    static void corruptLinesIgnored() throws Exception {
        Path dir = makeTempDir();
        String content = "THIS IS GARBAGE\n!!===???\nmetric=cpu_usage_percent value=50\nlevel=INFO message=\"ok\"\n";
        writeFile(dir, "corrupt.txt", content);
        new LogParserService().process(dir.resolve("corrupt.txt").toString(), dir.toString());
        String apm = Files.readString(dir.resolve("apm.json"));
        String app = Files.readString(dir.resolve("application.json"));
        assertTrue(apm.contains("cpu_usage_percent"), "valid APM still processed");
        assertTrue(app.contains("INFO"),              "valid APP still processed");
    }

    static void emptyInputAllFilesCreated() throws Exception {
        Path dir = makeTempDir();
        writeFile(dir, "empty.txt", "");
        new LogParserService().process(dir.resolve("empty.txt").toString(), dir.toString());
        assertTrue(Files.exists(dir.resolve("apm.json")),         "apm.json exists");
        assertTrue(Files.exists(dir.resolve("application.json")), "application.json exists");
        assertTrue(Files.exists(dir.resolve("request.json")),     "request.json exists");
    }

    // ── CLI ──────────────────────────────────────────────────────────
    static void mainParsesFileArg() {
        assertEquals("input.txt", Main.parseFileArgument(new String[]{"--file","input.txt"}), "file arg");
    }
    static void mainReturnsNullWhenMissing() {
        assertNull(Main.parseFileArgument(new String[]{}), "empty args");
        assertNull(Main.parseFileArgument(new String[]{"--file"}), "missing value");
    }
}

/** Minimal JSON parser used only by tests to verify output files. */
class SimpleJsonParser {
    private final String src;
    private int pos;
    SimpleJsonParser(String src) { this.src = src; this.pos = 0; }

    @SuppressWarnings("unchecked")
    Map<String,Object> parseMap() {
        skipWs(); expect('{'); skipWs();
        Map<String,Object> m = new LinkedHashMap<>();
        if (peek() == '}') { pos++; return m; }
        do {
            skipWs(); String key = parseString(); skipWs(); expect(':'); skipWs();
            m.put(key, parseValue()); skipWs();
        } while (tryConsume(','));
        expect('}'); return m;
    }
    @SuppressWarnings("unchecked")
    Object parseValue() {
        char c = peek();
        if (c == '"')  return parseString();
        if (c == '{')  return parseMap();
        if (c == '[')  return parseArray();
        if (c == 't')  { pos += 4; return Boolean.TRUE; }
        if (c == 'f')  { pos += 5; return Boolean.FALSE; }
        if (c == 'n')  { pos += 4; return null; }
        return parseNumber();
    }
    List<Object> parseArray() {
        expect('['); List<Object> list = new ArrayList<>();
        skipWs(); if (peek() == ']') { pos++; return list; }
        do { skipWs(); list.add(parseValue()); skipWs(); } while (tryConsume(','));
        expect(']'); return list;
    }
    String parseString() {
        expect('"'); StringBuilder sb = new StringBuilder();
        while (pos < src.length() && src.charAt(pos) != '"') {
            char c = src.charAt(pos++);
            if (c == '\\') { char esc = src.charAt(pos++);
                if (esc == 'n') sb.append('\n'); else if (esc == 't') sb.append('\t');
                else sb.append(esc); }
            else sb.append(c);
        }
        expect('"'); return sb.toString();
    }
    Number parseNumber() {
        int start = pos;
        while (pos < src.length() && "0123456789.-eE+".indexOf(src.charAt(pos)) >= 0) pos++;
        String s = src.substring(start, pos);
        if (s.contains(".") || s.contains("e") || s.contains("E")) return Double.parseDouble(s);
        return Long.parseLong(s);
    }
    char peek() { skipWs(); return pos < src.length() ? src.charAt(pos) : 0; }
    void expect(char c) { skipWs(); if (pos >= src.length() || src.charAt(pos) != c)
        throw new RuntimeException("Expected '"+c+"' at "+pos+", got '"+(pos<src.length()?src.charAt(pos):"EOF")+"'"); pos++; }
    boolean tryConsume(char c) { skipWs(); if (pos < src.length() && src.charAt(pos) == c) { pos++; return true; } return false; }
    void skipWs() { while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++; }
    // imports needed inside the class
    private static <K,V> Map<K,V> newMap() { return new java.util.LinkedHashMap<>(); }
}
