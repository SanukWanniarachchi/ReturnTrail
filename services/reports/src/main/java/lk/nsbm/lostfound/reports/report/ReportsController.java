package lk.nsbm.lostfound.reports.report;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {

    private static final Set<String> CATEGORIES = Set.of(
            "ELECTRONICS", "STUDENT_ID", "CLOTHING", "PERSONAL_ITEMS", "OTHER");

    private final ReportPersistenceService reportPersistenceService;
    private final PhotoUploadService photoUploadService;
    private final PhotoStorageService photoStorageService;

    public ReportsController(ReportPersistenceService reportPersistenceService,
                             PhotoUploadService photoUploadService,
                             PhotoStorageService photoStorageService) {
        this.reportPersistenceService = reportPersistenceService;
        this.photoUploadService = photoUploadService;
        this.photoStorageService = photoStorageService;
    }

    @GetMapping
    public ResponseEntity<?> listReports(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) String reportType) {
        String normalizedReportType = normalizeReportType(reportType);
        if (reportType != null && !reportType.isBlank() && normalizedReportType == null) {
            return validationError(Map.of("reportType", "Report type must be LOST or FOUND."));
        }

        String searchQuery = q == null || q.isBlank() ? null : q.trim();
        List<ReportSummary> summaries = reportPersistenceService
                .searchPublicReports(searchQuery, normalizedReportType)
                .stream()
                .map(ReportSummary::from)
                .toList();
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/mine")
    public ResponseEntity<?> listMyReports(Principal principal) {
        String ownerId = authenticatedAccountId(principal);
        if (ownerId == null) {
            return unauthorized();
        }
        List<ReportSummary> summaries = reportPersistenceService.findReportsByOwner(ownerId)
                .stream()
                .map(ReportSummary::from)
                .toList();
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/{reportId}")
    public ResponseEntity<?> getReport(@PathVariable String reportId) {
        return reportPersistenceService.findReportWithPhotos(reportId)
                .<ResponseEntity<?>>map(report -> ResponseEntity.ok(
                        ReportDetailsResponse.from(report,
                                photoId -> "/api/reports/photos/" + photoId)))
                .orElseGet(this::notFound);
    }

    @GetMapping("/photos/{photoId}")
    public ResponseEntity<?> getPhoto(@PathVariable String photoId) {
        if (!isValidUuid(photoId)) {
            return notFound();
        }

        ReportPhoto photo = reportPersistenceService.findAttachedPhoto(photoId).orElse(null);
        if (photo == null) {
            return notFound();
        }

        Path photoPath = photoStorageService.resolveStoredFile(photo.getStorageReference());
        if (!Files.isRegularFile(photoPath)) {
            return notFound();
        }

        MediaType mediaType = photo.getStorageReference().toLowerCase().endsWith(".png")
                ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        Resource image = new FileSystemResource(photoPath);
        return ResponseEntity.ok().contentType(mediaType).body(image);
    }

    @PostMapping(path = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadPhoto(@RequestParam("file") MultipartFile file,
                                         Principal principal) {
        String ownerId = authenticatedAccountId(principal);
        if (ownerId == null) {
            return unauthorized();
        }

        try {
            ReportPhoto photo = photoUploadService.upload(file, ownerId);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new PhotoUploadResponse(photo.getId()));
        } catch (PhotoStorageService.InvalidPhotoException exception) {
            return validationError(Map.of("file", exception.getMessage()));
        } catch (PhotoStorageService.PhotoTooLargeException exception) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(new ReportApiError("VALIDATION_ERROR", "Check the highlighted fields.",
                            Map.of("file", exception.getMessage())));
        } catch (PhotoStorageService.PhotoStorageException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ReportApiError("PHOTO_STORAGE_UNAVAILABLE",
                            "The image could not be stored. Please try again.", Map.of()));
        }
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createReport(@RequestBody CreateReportRequest request,
                                          Principal principal) {
        String ownerId = authenticatedAccountId(principal);
        if (ownerId == null) {
            return unauthorized();
        }

        Map<String, String> fieldErrors = validate(request);
        if (!fieldErrors.isEmpty()) {
            return validationError(fieldErrors);
        }

        Report report = new Report(ownerId, request.getItemName(), request.getReportType(),
                request.getCategory(), request.getCampusLocation(), request.getOccurredAt(),
                request.getDescription());

        try {
            Report savedReport = reportPersistenceService.createReport(
                    report, request.getPhotoIds(), ownerId);
            return ResponseEntity.status(HttpStatus.CREATED).body(ReportSummary.from(savedReport));
        } catch (ReportPersistenceService.MissingReportPhotosException exception) {
            return validationError(Map.of("photoIds", "One or more photo IDs were not found."));
        } catch (ReportPersistenceService.PhotoOwnershipException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ReportApiError("FORBIDDEN", "You can only attach photos you uploaded.", Map.of()));
        } catch (ReportPersistenceService.ReportPhotoAlreadyAttachedException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ReportApiError("CONFLICT", "A photo is already attached to a report.", Map.of()));
        }
    }

    private Map<String, String> validate(CreateReportRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (request == null) {
            errors.put("request", "Report details are required.");
            return errors;
        }

        if (isBlank(request.getItemName())) {
            errors.put("itemName", "Item name is required.");
        } else if (request.getItemName().length() > 150) {
            errors.put("itemName", "Item name must be 150 characters or fewer.");
        }

        String reportType = request.getReportType();
        if (!"LOST".equals(reportType) && !"FOUND".equals(reportType)) {
            errors.put("reportType", "Report type must be LOST or FOUND.");
        }

        if (request.getCategory() == null || !CATEGORIES.contains(request.getCategory())) {
            errors.put("category", "Select a valid category.");
        }

        if (isBlank(request.getCampusLocation())) {
            errors.put("campusLocation", "Campus location is required.");
        } else if (request.getCampusLocation().length() > 200) {
            errors.put("campusLocation", "Campus location must be 200 characters or fewer.");
        }

        if (request.getOccurredAt() == null) {
            errors.put("occurredAt", "Date and time are required.");
        }

        if (isBlank(request.getDescription())) {
            errors.put("description", "Description is required.");
        } else if (request.getDescription().length() > 2000) {
            errors.put("description", "Description must be 2000 characters or fewer.");
        }

        List<String> photoIds = request.getPhotoIds();
        if (photoIds == null) {
            errors.put("photoIds", "Provide a photo IDs array.");
        } else {
            if ("FOUND".equals(reportType) && (photoIds.size() < 2 || photoIds.size() > 3)) {
                errors.put("photoIds", "Found reports require two or three photos.");
            }
            if (new HashSet<>(photoIds).size() != photoIds.size()) {
                errors.put("photoIds", "Photo IDs must be distinct.");
            }
            for (String photoId : photoIds) {
                if (!isValidUuid(photoId)) {
                    errors.put("photoIds", "Every photo ID must be a valid UUID.");
                    break;
                }
            }
        }
        return errors;
    }

    private String authenticatedAccountId(Principal principal) {
        if (principal == null || isBlank(principal.getName())) {
            return null;
        }
        try {
            return UUID.fromString(principal.getName()).toString();
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private ResponseEntity<ReportApiError> validationError(Map<String, String> fieldErrors) {
        return ResponseEntity.badRequest()
                .body(new ReportApiError("VALIDATION_ERROR", "Check the highlighted fields.", fieldErrors));
    }

    private ResponseEntity<ReportApiError> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ReportApiError("UNAUTHORIZED", "Sign in to continue.", Map.of()));
    }

    private ResponseEntity<ReportApiError> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ReportApiError("NOT_FOUND", "The requested report or photo was not found.", Map.of()));
    }

    private String normalizeReportType(String reportType) {
        if (reportType == null || reportType.isBlank()) {
            return null;
        }
        String normalized = reportType.trim().toUpperCase(java.util.Locale.ROOT);
        return "LOST".equals(normalized) || "FOUND".equals(normalized) ? normalized : null;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isValidUuid(String value) {
        if (value == null) {
            return false;
        }
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
