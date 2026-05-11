package com.logparser.classifier;

import com.logparser.model.LogEntry;
import com.logparser.model.LogType;

import java.util.List;

/**
 * Iterates through all registered {@link LogClassifier} strategies and
 * returns the type of the first one that matches, or UNKNOWN.
 *
 * Design Pattern: CHAIN OF RESPONSIBILITY (backed by Strategy list).
 * Adding a new log type = add a new {@link LogClassifier} to the list.
 */
public class ClassificationRouter {

    private final List<LogClassifier> classifiers;

    public ClassificationRouter(List<LogClassifier> classifiers) {
        this.classifiers = classifiers;
    }

    public LogType classify(LogEntry entry) {
        for (LogClassifier classifier : classifiers) {
            if (classifier.matches(entry)) {
                return classifier.getType();
            }
        }
        return LogType.UNKNOWN;
    }
}
