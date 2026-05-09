package dev.insightj.core.diagnosis;

import dev.insightj.core.report.RecommendedFix;

import java.util.List;

public record Finding(
        FindingType type,
        Certainty certainty,
        String transactionName,
        String location,
        FindingEvidence evidence,
        String likelyCause,
        List<RecommendedFix> recommendedFixes,
        String expectedImpact
) {}
