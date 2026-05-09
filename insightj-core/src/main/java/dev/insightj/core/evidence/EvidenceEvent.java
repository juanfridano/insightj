package dev.insightj.core.evidence;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record EvidenceEvent(
        String eventId,
        String transactionId,
        String transactionName,
        String httpMethod,
        String path,
        String sqlRaw,
        String sqlNormalized,
        SqlOperation operation,
        double durationMs,
        Instant timestamp,
        List<StackFrameInfo> stackFrames,
        Map<String, String> tags
) {}
