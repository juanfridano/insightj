package dev.insightj.core;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * InsightReporter is responsible for aggregating query events collected during a trace window
 * and generating a JSON-formatted summary report.
 *
 * This class supports outputting to a timestamped file and is structured in a way
 * that allows additional diagnostic metrics to be added in the future.
 */
public class InsightReporter {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    /**
     * Generates a summary report based on a list of InsightEvent objects
     * and writes it to a timestamped file under target/insightj/.
     *
     * @param events the list of InsightEvent entries recorded during the current trace
     */
    public static void writeReport(List<InsightEvent> events) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        File reportDir = new File("target/insightj");
        if (!reportDir.exists()) {
            reportDir.mkdirs();
        }

        File reportFile = new File(reportDir, "insight-report-" + timestamp + ".json");

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalQueries", events.size());

        // Basic diagnostic: repeated SQL queries (possible N+1 symptom)
        summary.put("repeatedQueries", analyzeRepeatedQueries(events));

        // Full list of queries captured during the session
        summary.put("allQueries", extractAllQueries(events));

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(reportFile))) {
            writer.write(toJson(summary));
        } catch (IOException e) {
            throw new RuntimeException("Failed to write InsightJ report", e);
        }
    }

    /**
     * Extracts all query entries into a simplified list for output.
     *
     * @param events the recorded InsightEvents
     * @return a list of maps with sql and timestamp values
     */
    private static List<Map<String, Object>> extractAllQueries(List<InsightEvent> events) {
        return events.stream()
            .map(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sql", e.getSql());
                item.put("timestamp", e.getTimestamp());
                return item;
            }).toList();
    }

    /**
     * Identifies repeated SQL statements in the trace, which can be used
     * to detect potential N+1 issues or inefficient looping queries.
     *
     * @param events the recorded InsightEvents
     * @return a list of maps with the repeated SQL and their count
     */
    private static List<Map<String, Object>> analyzeRepeatedQueries(List<InsightEvent> events) {
        Map<String, Long> queryCounts = events.stream()
            .collect(Collectors.groupingBy(InsightEvent::getSql, LinkedHashMap::new, Collectors.counting()));

        return queryCounts.entrySet().stream()
            .filter(e -> e.getValue() > 1)
            .map(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sql", e.getKey());
                item.put("count", e.getValue());
                return item;
            }).toList();
    }

    /**
     * Converts a Map structure into a JSON-formatted string.
     * Simplified and manually constructed to avoid adding JSON library dependencies at this stage.
     *
     * @param data the map to serialize
     * @return a JSON-formatted string
     */
    private static String toJson(Map<String, Object> data) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        int size = data.size();
        int count = 0;
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            sb.append("  \"").append(entry.getKey()).append("\": ");
            sb.append(formatValue(entry.getValue()));
            if (++count < size) sb.append(",");
            sb.append("\n");
        }
        sb.append("}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static String formatValue(Object value) {
        if (value instanceof String) {
            return "\"" + value + "\"";
        } else if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        } else if (value instanceof List) {
            List<Object> list = (List<Object>) value;
            return list.stream().map(InsightReporter::formatValue).collect(Collectors.joining(", ", "[", "]"));
        } else if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            return map.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\": " + formatValue(e.getValue()))
                .collect(Collectors.joining(", ", "{", "}"));
        } else {
            return "null";
        }
    }
}

