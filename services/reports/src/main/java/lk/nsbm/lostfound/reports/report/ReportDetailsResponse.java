package lk.nsbm.lostfound.reports.report;

import java.time.Instant;
import java.util.List;
import java.util.function.Function;

public record ReportDetailsResponse(
        String id,
        String itemName,
        String reportType,
        String category,
        String campusLocation,
        Instant occurredAt,
        String status,
        String description,
        List<Photo> photos
) {
    public static ReportDetailsResponse from(Report report, Function<String, String> photoUrl) {
        List<Photo> photos = report.getPhotos().stream()
                .map(photo -> new Photo(photo.getId(), photoUrl.apply(photo.getId())))
                .toList();
        return new ReportDetailsResponse(
                report.getId(),
                report.getItemName(),
                report.getReportType(),
                report.getCategory(),
                report.getCampusLocation(),
                report.getOccurredAt(),
                report.getStatus(),
                report.getDescription(),
                photos
        );
    }

    public record Photo(String id, String url) {
    }
}
