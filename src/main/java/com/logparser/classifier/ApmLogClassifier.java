package com.logparser.classifier;

import com.logparser.model.LogEntry;
import com.logparser.model.LogType;

/**
 * Classifies a log entry as an APM log.
 * An APM log must have both a "metric" key and a "value" key.
 */
public class ApmLogClassifier implements LogClassifier {

    @Override
    public boolean matches(LogEntry entry) {
        return entry.hasKey("metric") && entry.hasKey("value");
    }

    @Override
    public LogType getType() {
        return LogType.APM;
    }
}
