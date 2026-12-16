package lk.nsbm.lostfound.reports.report;

import java.time.Instant;
import java.util.List;

public record MatchingContextResponse(Entry source, List<Entry> candidates) {

    public static MatchingContextResponse from(Report source, List<Report> candidates) {
        return new MatchingContextResponse(
                Entry.from(source),
                candidates.stream().map(Entry::from).toList()
        );
    }

    public record Entry(
            String id,
            String itemName,
            String reportType,
            String category,
            String description,
            String campusLocation,
            Instant occurredAt,
            String status,
            String ownerId
    ) {
        private static Entry from(Report report) {
            return new Entry(report.getId(), report.getItemName(), report.getReportType(),
                    report.getCategory(), report.getDescription(), report.getCampusLocation(),
                    report.getOccurredAt(), report.getStatus(), report.getOwnerId());
        }
    }
}
