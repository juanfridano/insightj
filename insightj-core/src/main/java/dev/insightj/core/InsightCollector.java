package dev.insightj.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects runtime SQL query insights on a per-thread basis.
 * <p>
 * This class uses a ThreadLocal to isolate query event data per request or logical operation.
 * Each thread gets its own list of {@link InsightEvent} entries.
 * Useful for identifying performance issues like repeated entity loads or potential N+1 problems.
 */
public class InsightCollector {

    private static final ThreadLocal<List<InsightEvent>> currentTrace = ThreadLocal.withInitial(ArrayList::new);

    /**
     * Records a new SQL execution event in the current thread's trace.
     *
     * @param event the InsightEvent to record
     */
    public static void record(InsightEvent event) {
        currentTrace.get().add(event);
    }

    /**
     * Returns the list of SQL events recorded in the current thread.
     *
     * @return an unmodifiable list of InsightEvents
     */
    public static List<InsightEvent> getCurrentTrace() {
        return Collections.unmodifiableList(currentTrace.get());
    }

    /**
     * Clears the current thread's recorded events.
     * Should be called at the end of a trace window to avoid memory leaks.
     */
    public static void clear() {
        currentTrace.remove();
    }
}