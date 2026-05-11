package com.logparser.classifier;

import com.logparser.model.LogEntry;
import com.logparser.model.LogType;

/**
 * Classifies a log entry as a Request log.
 * A Request log must have "request_method", "request_url",
 * "response_status", and "response_time_ms" keys.
 */
public class RequestLogClassifier implements LogClassifier {

    @Override
    public boolean matches(LogEntry entry) {
        return entry.hasKey("request_method")
                && entry.hasKey("request_url")
                && entry.hasKey("response_status")
                && entry.hasKey("response_time_ms");
    }

    @Override
    public LogType getType() {
        return LogType.REQUEST;
    }
}
