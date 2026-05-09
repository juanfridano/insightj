package dev.insightj.spring.web;

import dev.insightj.core.evidence.EvidenceBatch;
import dev.insightj.core.evidence.EvidenceJsonWriter;
import dev.insightj.spring.InsightJProperties;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;

public class EvidenceFlushFilter {
    private final InsightJProperties properties;
    private final EvidenceJsonWriter writer = new EvidenceJsonWriter();
    public EvidenceFlushFilter(InsightJProperties properties) { this.properties = properties; }
    public void flush(InsightJRequestContext context) throws IOException {
        if (context == null || context.events().isEmpty()) return;
        EvidenceBatch batch = new EvidenceBatch(properties.getServiceName(), "0.1.0-SNAPSHOT", "local", context.transactionId(), context.transactionName(), context.startedAt(), Instant.now(), context.events());
        String safeName = context.transactionName().replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^-|-$", "").toLowerCase();
        writer.write(batch, Path.of(properties.getOutputDir(), safeName + "-" + context.transactionId() + ".json"));
    }
}
