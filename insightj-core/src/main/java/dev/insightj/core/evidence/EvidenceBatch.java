package dev.insightj.core.evidence;

import java.time.Instant;
import java.util.List;

public record EvidenceBatch(
        String serviceName,
        String serviceVersion,
        String environment,
        String transactionId,
        String transactionName,
        Instant startedAt,
        Instant endedAt,
        List<EvidenceEvent> events
) {}
