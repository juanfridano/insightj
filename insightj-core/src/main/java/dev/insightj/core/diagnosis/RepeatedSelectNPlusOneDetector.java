package dev.insightj.core.diagnosis;

import dev.insightj.core.evidence.EvidenceEvent;
import dev.insightj.core.evidence.SqlOperation;
import dev.insightj.core.evidence.StackFrameInfo;
import dev.insightj.core.report.RecommendedFix;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class RepeatedSelectNPlusOneDetector implements DiagnosisEngine {
    private static final int DEFAULT_THRESHOLD = 20;

    @Override
    public List<Finding> diagnose(List<EvidenceEvent> events) {
        Map<String, List<EvidenceEvent>> bySql = events.stream()
                .filter(event -> event.operation() == SqlOperation.SELECT)
                .collect(Collectors.groupingBy(EvidenceEvent::sqlNormalized));

        return bySql.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= DEFAULT_THRESHOLD)
                .map(entry -> toFinding(entry.getKey(), entry.getValue(), events.size()))
                .sorted(Comparator.comparing((Finding finding) -> finding.evidence().repeatedQueryCount()).reversed())
                .toList();
    }

    private Finding toFinding(String sqlPattern, List<EvidenceEvent> repeatedEvents, int totalQueryCount) {
        EvidenceEvent representative = repeatedEvents.get(0);
        List<StackFrameInfo> stack = representative.stackFrames() == null ? List.of() : representative.stackFrames();
        String location = stack.stream()
                .filter(StackFrameInfo::userCode)
                .findFirst()
                .map(frame -> frame.className() + "." + frame.methodName() + "(" + frame.fileName() + ":" + frame.lineNumber() + ")")
                .orElse("unknown user-code frame");
        double totalDuration = repeatedEvents.stream().mapToDouble(EvidenceEvent::durationMs).sum();

        return new Finding(
                FindingType.REPEATED_SELECT_N_PLUS_ONE,
                location.startsWith("unknown") ? Certainty.POSSIBLE : Certainty.LIKELY,
                representative.transactionName(),
                location,
                new FindingEvidence(repeatedEvents.size(), totalQueryCount, sqlPattern, totalDuration, stack),
                "A repeated SELECT pattern suggests a lazy association is being traversed once per parent row.",
                List.of(
                        new RecommendedFix("DTO projection", "Best for read-only endpoint responses.", "select new ... DTO(...) from ..."),
                        new RecommendedFix("@EntityGraph or JOIN FETCH", "Best when intentionally loading an aggregate.", "@EntityGraph(attributePaths = {...})")
                ),
                "Reduce many repeated child queries to 1-2 deliberate queries."
        );
    }
}
