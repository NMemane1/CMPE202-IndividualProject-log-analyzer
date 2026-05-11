package com.logparser.classifier;

import com.logparser.model.LogEntry;
import com.logparser.model.LogType;

/**
 * Strategy interface for classifying a log entry into a {@link LogType}.
 *
 * Design Pattern: STRATEGY
 * Each concrete classifier encapsulates one classification algorithm.
 * New log types can be added simply by providing a new implementation —
 * the rest of the application doesn't change.
 */
public interface LogClassifier {

    /**
     * @return true if this classifier can handle the given entry
     */
    boolean matches(LogEntry entry);

    /**
     * @return the {@link LogType} this classifier produces
     */
    LogType getType();
}
