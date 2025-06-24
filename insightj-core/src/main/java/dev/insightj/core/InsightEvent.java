package dev.insightj.core;

/**
 * Represents a single SQL query execution event.
 * <p>
 * Captures the raw SQL and a timestamp indicating when the query was executed.
 * This class may be extended in the future to include additional metadata like execution time or stack trace.
 */
public class InsightEvent {

    private final String sql;
    private final long timestamp;

    /**
     * Creates a new InsightEvent for a given SQL statement.
     *
     * @param sql the SQL string that was executed
     */
    public InsightEvent(String sql) {
        this.sql = sql;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * Returns the SQL query that was executed.
     *
     * @return the raw SQL string
     */
    public String getSql() {
        return sql;
    }

    /**
     * Returns the timestamp when the query was recorded.
     *
     * @return time in milliseconds
     */
    public long getTimestamp() {
        return timestamp;
    }
}