package dev.insightj.core;

/**
 * Defines a lifecycle boundary for a query insight session.
 * <p>
 * Used to wrap a request, test, or other scoped operation in order to automatically manage query tracing.
 * Automatically clears recorded insight data on creation and close.
 * <p>
 * Should be used in a try-with-resources block to guarantee cleanup.
 */
public class InsightContext implements AutoCloseable {

    /**
     * Initializes a new insight context and clears any existing events in the thread.
     */
    public InsightContext() {
        InsightCollector.clear();
    }

    /**
     * Cleans up the thread-local data. Called automatically when the context closes.
     */
    @Override
    public void close() {
        InsightCollector.clear();
    }
}