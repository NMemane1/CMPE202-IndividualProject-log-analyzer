package com.logparser;

import com.logparser.aggregator.ApmAggregator;
import com.logparser.aggregator.ApplicationAggregator;
import com.logparser.aggregator.LogAggregator;
import com.logparser.aggregator.RequestAggregator;
import com.logparser.classifier.*;
import com.logparser.model.LogEntry;
import com.logparser.model.LogType;
import com.logparser.parser.LogLineParser;
import com.logparser.writer.JsonWriter;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates the full log-parsing pipeline.
 * Design Pattern: STRATEGY — aggregators and classifiers are interchangeable.
 */
public class LogParserService {

    private final LogLineParser lineParser;
    private final ClassificationRouter router;
    private final Map<LogType, LogAggregator> aggregators;
    private final JsonWriter writer;

    public LogParserService() {
        this.lineParser = new LogLineParser();
        this.router = new ClassificationRouter(List.of(
                new ApmLogClassifier(),
                new ApplicationLogClassifier(),
                new RequestLogClassifier()
        ));
        this.aggregators = new EnumMap<>(LogType.class);
        this.aggregators.put(LogType.APM,         new ApmAggregator());
        this.aggregators.put(LogType.APPLICATION,  new ApplicationAggregator());
        this.aggregators.put(LogType.REQUEST,      new RequestAggregator());
        this.writer = new JsonWriter();
    }

    // Package-private constructor for testing
    LogParserService(LogLineParser lineParser,
                     ClassificationRouter router,
                     Map<LogType, LogAggregator> aggregators,
                     JsonWriter writer) {
        this.lineParser  = lineParser;
        this.router      = router;
        this.aggregators = aggregators;
        this.writer      = writer;
    }

    public void process(String inputFilePath, String outputDir) throws IOException {
        String dir = outputDir.endsWith("/") ? outputDir : outputDir + "/";
        try (BufferedReader reader = new BufferedReader(new FileReader(inputFilePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                LogEntry entry = lineParser.parse(line);
                LogType  type  = router.classify(entry);
                LogAggregator agg = aggregators.get(type);
                if (agg != null) agg.accept(entry);
            }
        }
        writer.write(dir + "apm.json",         aggregators.get(LogType.APM).getResult());
        writer.write(dir + "application.json",  aggregators.get(LogType.APPLICATION).getResult());
        writer.write(dir + "request.json",      aggregators.get(LogType.REQUEST).getResult());
        System.out.println("Output written to: " + dir);
    }

    // Expose aggregators for testing
    Map<LogType, LogAggregator> getAggregators() { return aggregators; }
}
