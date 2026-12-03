package lk.nsbm.lostfound.reports.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportPersistenceService {

    private final ReportRepository reportRepository;
    private final ReportPhotoRepository reportPhotoRepository;

    public ReportPersistenceService(ReportRepository reportRepository,
                                    ReportPhotoRepository reportPhotoRepository) {
        this.reportRepository = reportRepository;
        this.reportPhotoRepository = reportPhotoRepository;
    }

    @Transactional
    public Report save(Report report) {
        return reportRepository.save(report);
    }

    @Transactional(readOnly = true)
    public Report requireById(String reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));
    }

    @Transactional(readOnly = true)
    public java.util.List<ReportPhoto> findPhotos(Iterable<String> photoIds) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        photoIds.forEach(ids::add);
        return reportPhotoRepository.findAllByIdIn(ids);
    }

    @Transactional
    public ReportPhoto savePhoto(ReportPhoto photo) {
        return reportPhotoRepository.save(photo);
    }
}
