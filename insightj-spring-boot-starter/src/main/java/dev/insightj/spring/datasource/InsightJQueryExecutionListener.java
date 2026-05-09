package dev.insightj.spring.datasource;

import dev.insightj.core.evidence.*;
import dev.insightj.spring.web.InsightJRequestContext;
import net.ttddyy.dsproxy.ExecutionInfo;
import net.ttddyy.dsproxy.QueryInfo;
import net.ttddyy.dsproxy.listener.QueryExecutionListener;
import java.time.Instant;
import java.util.*;

public class InsightJQueryExecutionListener implements QueryExecutionListener {
    @Override public void beforeQuery(ExecutionInfo execInfo, List<QueryInfo> queryInfoList) { }
    @Override public void afterQuery(ExecutionInfo execInfo, List<QueryInfo> queryInfoList) {
        InsightJRequestContext context = InsightJRequestContext.current();
        if (context == null) return;
        for (QueryInfo queryInfo : queryInfoList) {
            String sql = queryInfo.getQuery();
            context.add(new EvidenceEvent(UUID.randomUUID().toString(), context.transactionId(), context.transactionName(), context.httpMethod(), context.path(), sql, SqlNormalizer.normalize(sql), operation(sql), execInfo.getElapsedTime(), Instant.now(), stackFrames(), Map.of()));
        }
    }
    private SqlOperation operation(String sql) {
        if (sql == null || sql.isBlank()) return SqlOperation.OTHER;
        return switch (sql.stripLeading().split("\\s+", 2)[0].toLowerCase(Locale.ROOT)) { case "select" -> SqlOperation.SELECT; case "insert" -> SqlOperation.INSERT; case "update" -> SqlOperation.UPDATE; case "delete" -> SqlOperation.DELETE; default -> SqlOperation.OTHER; };
    }
    private List<StackFrameInfo> stackFrames() {
        return Arrays.stream(Thread.currentThread().getStackTrace()).filter(f -> f.getClassName().startsWith("dev.insightj.demo")).map(f -> new StackFrameInfo(f.getClassName(), f.getMethodName(), f.getFileName(), f.getLineNumber(), true)).limit(12).toList();
    }
}
