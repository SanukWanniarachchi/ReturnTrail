package lk.nsbm.lostfound.reports.report;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
            "ELECTRONICS",
            "STUDENT_ID",
            "CLOTHING",
            "PERSONAL_ITEMS",
            "OTHER"
    );

    @PostMapping
    public ResponseEntity<?> createReport(
            @RequestBody CreateReportRequest request) {

        Map<String, String> fieldErrors = new HashMap<>();

        // Validate item name
        if (isBlank(request.getItemName())) {
            fieldErrors.put("itemName",
                    "Item name is required.");
        }

        // Validate report type
        String reportType = request.getReportType();

        if (!"LOST".equals(reportType)
                && !"FOUND".equals(reportType)) {
            fieldErrors.put("reportType",
                    "Report type must be LOST or FOUND.");
        }

        // Validate category
        if (request.getCategory() == null
                || !CATEGORIES.contains(request.getCategory())) {
            fieldErrors.put("category",
                    "Select a valid category.");
        }

        // Validate campus location
        if (isBlank(request.getCampusLocation())) {
            fieldErrors.put("campusLocation",
                    "Campus location is required.");
        }

        // Validate date and time
        if (request.getOccurredAt() == null) {
            fieldErrors.put("occurredAt",
                    "Date and time are required.");
        }

        // Validate description
        if (isBlank(request.getDescription())) {
            fieldErrors.put("description",
                    "Description is required.");
        }

        // Validate photo IDs
        List<String> photoIds = request.getPhotoIds();

        if (photoIds == null) {
            fieldErrors.put("photoIds",
                    "Provide a photo IDs array.");
        } else {

            if ("FOUND".equals(reportType)
                    && (photoIds.size() < 2
                    || photoIds.size() > 3)) {

                fieldErrors.put("photoIds",
                        "Found reports require two or three photos.");
            }

            if (new HashSet<>(photoIds).size()
                    != photoIds.size()) {

                fieldErrors.put("photoIds",
                        "Photo IDs must be distinct.");
            }

            for (String photoId : photoIds) {
                if (!isValidUuid(photoId)) {
                    fieldErrors.put("photoIds",
                            "Every photo ID must be a valid UUID.");
                    break;
                }
            }
        }

        // Return validation errors
        if (!fieldErrors.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "code", "VALIDATION_ERROR",
                            "message", "Check the highlighted fields.",
                            "fieldErrors", fieldErrors
                    )
            );
        }

        // Temporary response for local validation testing.
        // Database persistence and authentication are not implemented.
        return ResponseEntity.ok(
                Map.of(
                        "message", "Report validation successful.",
                        "validated", true
                )
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isValidUuid(String value) {
        if (value == null) {
            return false;
        }

        try {
            return UUID.fromString(value)
                    .toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}

