package com.logparser.aggregator;

import com.logparser.model.LogEntry;

/**
 * Strategy interface for aggregating log entries of a specific type.
 *
 * Design Pattern: STRATEGY
 * Each concrete aggregator accumulates its own data and knows how to
 * produce the final result object ready for JSON serialization.
 */
public interface LogAggregator {

    /**
     * Accumulate a single log entry into this aggregator's internal state.
     */
    void accept(LogEntry entry);

    /**
     * Return the aggregated result as a plain Java object suitable for
     * Jackson JSON serialization.
     */
    Object getResult();
}
