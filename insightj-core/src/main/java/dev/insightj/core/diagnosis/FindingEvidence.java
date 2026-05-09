package dev.insightj.core.diagnosis;

import dev.insightj.core.evidence.StackFrameInfo;

import java.util.List;

public record FindingEvidence(
        int repeatedQueryCount,
        int totalQueryCount,
        String sqlPattern,
        double totalDurationMs,
        List<StackFrameInfo> representativeStack
) {}
