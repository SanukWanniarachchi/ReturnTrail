package lk.nsbm.lostfound.reports.report;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class PhotoUploadService {

    private final PhotoStorageService photoStorageService;
    private final ReportPersistenceService reportPersistenceService;

    public PhotoUploadService(PhotoStorageService photoStorageService,
                              ReportPersistenceService reportPersistenceService) {
        this.photoStorageService = photoStorageService;
        this.reportPersistenceService = reportPersistenceService;
    }

    public ReportPhoto upload(MultipartFile file, String uploaderId) {
        String photoId = UUID.randomUUID().toString();
        String storageReference = photoStorageService.store(file, photoId);
        ReportPhoto photo = new ReportPhoto(photoId, uploaderId, storageReference);

        try {
            return reportPersistenceService.savePhoto(photo);
        } catch (RuntimeException saveFailure) {
            try {
                photoStorageService.delete(storageReference);
            } catch (RuntimeException cleanupFailure) {
                saveFailure.addSuppressed(cleanupFailure);
            }
            throw saveFailure;
        }
    }
}
