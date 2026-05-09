package dev.insightj.core.evidence;

public final class SqlNormalizer {
    private SqlNormalizer() {}

    public static String normalize(String sql) {
        if (sql == null || sql.isBlank()) {
            return "";
        }
        return sql
                .replaceAll("'([^']|'')*'", "?")
                .replaceAll("\\b\\d+\\b", "?")
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase();
    }
}
