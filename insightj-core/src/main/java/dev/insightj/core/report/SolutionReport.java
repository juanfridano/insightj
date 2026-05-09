package dev.insightj.core.report;

import dev.insightj.core.diagnosis.Finding;

import java.util.List;

public record SolutionReport(List<Finding> findings) {}
