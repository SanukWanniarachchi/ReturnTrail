package lk.nsbm.lostfound.reports.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
    public List<Report> searchPublicReports(String query, String reportType) {
        return reportRepository.searchPublicReports(query, reportType);
    }

    @Transactional(readOnly = true)
    public List<Report> findReportsByOwner(String ownerId) {
        return reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(ownerId);
    }

    @Transactional(readOnly = true)
    public Optional<Report> findReportWithPhotos(String reportId) {
        return reportRepository.findWithPhotosById(reportId);
    }

    @Transactional(readOnly = true)
    public Optional<MatchingContextResponse> findMatchingContext(String reportId) {
        return reportRepository.findById(reportId).map(source -> {
            List<Report> candidates = "OPEN".equals(source.getStatus())
                    ? reportRepository.findOpenCandidates(
                            "LOST".equals(source.getReportType()) ? "FOUND" : "LOST",
                            source.getOwnerId())
                    : List.of();
            return MatchingContextResponse.from(source, candidates);
        });
    }

    @Transactional(readOnly = true)
    public Optional<ReportPhoto> findAttachedPhoto(String photoId) {
        return reportPhotoRepository.findByIdAndReportIsNotNull(photoId);
    }

    @Transactional(readOnly = true)
    public java.util.List<ReportPhoto> findPhotos(Iterable<String> photoIds) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        photoIds.forEach(ids::add);
        return reportPhotoRepository.findAllByIdIn(ids);
    }

    @Transactional
    public Report createReport(Report report, List<String> photoIds, String ownerId) {
        if (photoIds == null || new HashSet<>(photoIds).size() != photoIds.size()) {
            throw new IllegalArgumentException("Photo IDs must be provided once each.");
        }

        if (!photoIds.isEmpty()) {
            List<ReportPhoto> photos = reportPhotoRepository.lockAllByIds(photoIds);
            if (photos.size() != photoIds.size()) {
                throw new MissingReportPhotosException();
            }

            for (ReportPhoto photo : photos) {
                if (!ownerId.equals(photo.getUploaderId())) {
                    throw new PhotoOwnershipException();
                }
                if (photo.getReport() != null) {
                    throw new ReportPhotoAlreadyAttachedException();
                }
            }

            Set<String> requestedIds = new HashSet<>(photoIds);
            for (ReportPhoto photo : photos) {
                if (requestedIds.remove(photo.getId())) {
                    report.addPhoto(photo);
                }
            }
        }

        return reportRepository.save(report);
    }

    @Transactional
    public ReportPhoto savePhoto(ReportPhoto photo) {
        return reportPhotoRepository.save(photo);
    }

    public static class MissingReportPhotosException extends RuntimeException {
    }

    public static class PhotoOwnershipException extends RuntimeException {
    }

    public static class ReportPhotoAlreadyAttachedException extends RuntimeException {
    }
}
