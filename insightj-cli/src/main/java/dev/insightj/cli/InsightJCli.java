package dev.insightj.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.insightj.core.diagnosis.Finding;
import dev.insightj.core.diagnosis.RepeatedSelectNPlusOneDetector;
import dev.insightj.core.evidence.EvidenceBatch;
import dev.insightj.core.evidence.EvidenceEvent;
import dev.insightj.core.report.SolutionReport;
import dev.insightj.core.report.SolutionReportWriter;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.List;

@Command(name = "insightj", mixinStandardHelpOptions = true, description = "Analyze InsightJ evidence JSON for Hibernate/JPA N+1 query patterns.")
public class InsightJCli implements Runnable {
    @Option(names = {"-i", "--input", "-e", "--evidence"}, required = true, description = "Path to InsightJ EvidenceBatch JSON.")
    private Path input;

    @Option(names = {"-o", "--output"}, description = "Optional path for SolutionReport JSON.")
    private Path outputFile;

    @Option(names = "--json", description = "Print SolutionReport JSON instead of the human summary.")
    private boolean json;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static void main(String[] args) {
        System.exit(new CommandLine(new InsightJCli()).execute(args));
    }

    @Override
    public void run() {
        try {
            EvidenceBatch batch = objectMapper.readValue(input.toFile(), EvidenceBatch.class);
            List<EvidenceEvent> events = batch.events() == null ? List.of() : batch.events();
            List<Finding> findings = new RepeatedSelectNPlusOneDetector().diagnose(events);
            SolutionReport report = new SolutionReport(findings);

            if (outputFile != null) {
                new SolutionReportWriter().write(report, outputFile);
            }

            if (json) {
                System.out.println(objectMapper.writeValueAsString(report));
            } else {
                printSummary(batch, events.size(), findings);
                if (outputFile != null) {
                    System.out.printf("Wrote report: %s%n", outputFile);
                }
            }
        } catch (Exception e) {
            throw new CommandLine.ExecutionException(new CommandLine(this), "Failed to analyze evidence JSON: " + e.getMessage(), e);
        }
    }

    private void printSummary(EvidenceBatch batch, int eventCount, List<Finding> findings) {
        System.out.printf("InsightJ analysis for %s (%s)%n", batch.transactionName(), batch.transactionId());
        System.out.printf("Queries analyzed: %d%n", eventCount);
        System.out.printf("Findings: %d%n", findings.size());

        if (findings.isEmpty()) {
            System.out.println("No repeated SELECT N+1 patterns found.");
            return;
        }

        for (int i = 0; i < findings.size(); i++) {
            Finding finding = findings.get(i);
            System.out.printf("%n%d) %s [%s]%n", i + 1, finding.type(), finding.certainty());
            System.out.printf("   Transaction: %s%n", finding.transactionName());
            System.out.printf("   Location: %s%n", finding.location());
            System.out.printf("   Repeated SELECTs: %d/%d%n", finding.evidence().repeatedQueryCount(), finding.evidence().totalQueryCount());
            System.out.printf("   SQL pattern: %s%n", finding.evidence().sqlPattern());
            System.out.printf("   Total repeated duration: %.2f ms%n", finding.evidence().totalDurationMs());
            System.out.printf("   Likely cause: %s%n", finding.likelyCause());
            System.out.printf("   Suggested fixes: %s%n", finding.recommendedFixes().stream().map(fix -> fix.name()).toList());
            System.out.printf("   Expected impact: %s%n", finding.expectedImpact());
        }
    }
}
