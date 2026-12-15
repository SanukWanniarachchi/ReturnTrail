package lk.nsbm.lostfound.reports.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportReturnService {

    private final ReportRepository reportRepository;

    public ReportReturnService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Transactional
    public void closeReports(String recoveryId, String lostReportId, String foundReportId) {
        if (recoveryId == null || recoveryId.isBlank()
                || lostReportId == null || foundReportId == null
                || lostReportId.equals(foundReportId)) {
            throw new InvalidReportPairException();
        }

        List<Report> reports = reportRepository.lockAllByIds(List.of(lostReportId, foundReportId));
        if (reports.size() != 2) {
            throw new ReportsNotFoundException();
        }

        Report lostReport = reports.stream()
                .filter(report -> lostReportId.equals(report.getId()))
                .findFirst()
                .orElseThrow(ReportsNotFoundException::new);
        Report foundReport = reports.stream()
                .filter(report -> foundReportId.equals(report.getId()))
                .findFirst()
                .orElseThrow(ReportsNotFoundException::new);

        if (!"LOST".equals(lostReport.getReportType())
                || !"FOUND".equals(foundReport.getReportType())) {
            throw new InvalidReportPairException();
        }

        boolean alreadyReturnedForThisRecovery = "RETURNED".equals(lostReport.getStatus())
                && "RETURNED".equals(foundReport.getStatus())
                && recoveryId.equals(lostReport.getReturnRecoveryId())
                && recoveryId.equals(foundReport.getReturnRecoveryId());
        if (alreadyReturnedForThisRecovery) {
            return;
        }

        boolean bothOpenAndUnlinked = "OPEN".equals(lostReport.getStatus())
                && "OPEN".equals(foundReport.getStatus())
                && lostReport.getReturnRecoveryId() == null
                && foundReport.getReturnRecoveryId() == null;
        if (!bothOpenAndUnlinked) {
            throw new ReportsAlreadyReturnedException();
        }

        lostReport.markReturnedForRecovery(recoveryId);
        foundReport.markReturnedForRecovery(recoveryId);
        reportRepository.saveAll(List.of(lostReport, foundReport));
    }

    public static class ReportsNotFoundException extends RuntimeException {
    }

    public static class InvalidReportPairException extends RuntimeException {
    }

    public static class ReportsAlreadyReturnedException extends RuntimeException {
    }
}
