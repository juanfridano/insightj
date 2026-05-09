package dev.insightj.spring.web;

import dev.insightj.core.evidence.EvidenceEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class InsightJRequestContext {
    private static final ThreadLocal<InsightJRequestContext> CURRENT = new ThreadLocal<>();
    private final String transactionId = UUID.randomUUID().toString();
    private final String httpMethod;
    private final String path;
    private final String transactionName;
    private final Instant startedAt = Instant.now();
    private final List<EvidenceEvent> events = new ArrayList<>();
    public InsightJRequestContext(String httpMethod, String path) { this.httpMethod = httpMethod; this.path = path; this.transactionName = httpMethod + " " + path; }
    public static void start(String httpMethod, String path) { CURRENT.set(new InsightJRequestContext(httpMethod, path)); }
    public static InsightJRequestContext current() { return CURRENT.get(); }
    public static void clear() { CURRENT.remove(); }
    public void add(EvidenceEvent event) { events.add(event); }
    public String transactionId() { return transactionId; }
    public String httpMethod() { return httpMethod; }
    public String path() { return path; }
    public String transactionName() { return transactionName; }
    public Instant startedAt() { return startedAt; }
    public List<EvidenceEvent> events() { return List.copyOf(events); }
}
