package dev.insightj.core.diagnosis;

import dev.insightj.core.evidence.EvidenceEvent;

import java.util.List;

public interface DiagnosisEngine {
    List<Finding> diagnose(List<EvidenceEvent> events);
}
