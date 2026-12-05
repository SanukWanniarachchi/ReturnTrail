package lk.nsbm.lostfound.reports.report;

import java.time.Instant;

public record ReportSummary(
        String id,
        String itemName,
        String reportType,
        String category,
        String campusLocation,
        Instant occurredAt,
        String status
) {
    public static ReportSummary from(Report report) {
        return new ReportSummary(
                report.getId(),
                report.getItemName(),
                report.getReportType(),
                report.getCategory(),
                report.getCampusLocation(),
                report.getOccurredAt(),
                report.getStatus()
        );
    }
}
