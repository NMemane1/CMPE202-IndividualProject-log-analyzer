package com.logparser.classifier;

import com.logparser.model.LogEntry;
import com.logparser.model.LogType;

/**
 * Classifies a log entry as an Application log.
 * An Application log must have a "level" key and a "message" key.
 */
public class ApplicationLogClassifier implements LogClassifier {

    @Override
    public boolean matches(LogEntry entry) {
        return entry.hasKey("level") && entry.hasKey("message");
    }

    @Override
    public LogType getType() {
        return LogType.APPLICATION;
    }
}
