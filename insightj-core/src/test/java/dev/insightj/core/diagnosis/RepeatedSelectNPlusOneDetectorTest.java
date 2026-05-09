package dev.insightj.core.diagnosis;

import dev.insightj.core.evidence.EvidenceEvent;
import dev.insightj.core.evidence.SqlOperation;
import dev.insightj.core.evidence.StackFrameInfo;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepeatedSelectNPlusOneDetectorTest {
    @Test
    void flagsRepeatedSelectPatternAtThreshold() {
        List<EvidenceEvent> events = IntStream.range(0, 20)
                .mapToObj(i -> new EvidenceEvent(
                        "evt-" + i,
                        "txn-1",
                        "GET /api/orders",
                        "GET",
                        "/api/orders",
                        "select * from order_items where order_id = " + i,
                        "select * from order_items where order_id = ?",
                        SqlOperation.SELECT,
                        1.5,
                        Instant.parse("2026-05-09T03:00:00Z"),
                        List.of(new StackFrameInfo("dev.insightj.demo.web.OrderMapper", "toResponse", "OrderMapper.java", 18, true)),
                        Map.of()))
                .toList();

        List<Finding> findings = new RepeatedSelectNPlusOneDetector().diagnose(events);

        assertEquals(1, findings.size());
        assertEquals(FindingType.REPEATED_SELECT_N_PLUS_ONE, findings.get(0).type());
        assertEquals(20, findings.get(0).evidence().repeatedQueryCount());
    }
}
