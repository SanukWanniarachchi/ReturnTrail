package lk.nsbm.lostfound.reports.report;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/reports")
public class InternalReportsController {

    private final ReportPersistenceService reportPersistenceService;
    private final ReportReturnService reportReturnService;
    private final InternalServiceTokenVerifier tokenVerifier;

    public InternalReportsController(ReportPersistenceService reportPersistenceService,
                                     ReportReturnService reportReturnService,
                                     InternalServiceTokenVerifier tokenVerifier) {
        this.reportPersistenceService = reportPersistenceService;
        this.reportReturnService = reportReturnService;
        this.tokenVerifier = tokenVerifier;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ReportApiError> malformedRequest() {
        return ResponseEntity.badRequest().body(validationError(Map.of(
                "request", "Provide valid JSON return details.")));
    }

    @GetMapping("/{reportId}/matching-context")
    public ResponseEntity<?> matchingContext(
            @PathVariable String reportId,
            @RequestHeader(value = InternalServiceTokenVerifier.HEADER_NAME, required = false) String serviceToken) {
        if (!tokenVerifier.isValid(serviceToken)) {
            return unauthorized();
        }
        if (!isValidUuid(reportId)) {
            return notFound();
        }

        return reportPersistenceService.findMatchingContext(reportId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(this::notFound);
    }

    @PostMapping("/return")
    public ResponseEntity<?> returnReports(
            @RequestBody ReturnReportsRequest request,
            @RequestHeader(value = InternalServiceTokenVerifier.HEADER_NAME, required = false) String serviceToken) {
        if (!tokenVerifier.isValid(serviceToken)) {
            return unauthorized();
        }

        Map<String, String> fieldErrors = validate(request);
        if (!fieldErrors.isEmpty()) {
            return ResponseEntity.badRequest().body(validationError(fieldErrors));
        }

        try {
            reportReturnService.closeReports(request.getRecoveryId(),
                    request.getLostReportId(), request.getFoundReportId());
            return ResponseEntity.noContent().build();
        } catch (ReportReturnService.ReportsNotFoundException exception) {
            return notFound();
        } catch (ReportReturnService.InvalidReportPairException exception) {
            return ResponseEntity.badRequest().body(validationError(Map.of(
                    "lostReportId", "Provide one LOST report and one FOUND report.")));
        } catch (ReportReturnService.ReportsAlreadyReturnedException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ReportApiError("CONFLICT",
                            "One or both reports have already been returned.", Map.of()));
        }
    }

    private Map<String, String> validate(ReturnReportsRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (request == null) {
            errors.put("request", "Return details are required.");
            return errors;
        }
        if (!isValidUuid(request.getRecoveryId())) {
            errors.put("recoveryId", "Recovery ID must be a valid UUID.");
        }
        if (!isValidUuid(request.getLostReportId())) {
            errors.put("lostReportId", "Lost report ID must be a valid UUID.");
        }
        if (!isValidUuid(request.getFoundReportId())) {
            errors.put("foundReportId", "Found report ID must be a valid UUID.");
        }
        if (request.getLostReportId() != null
                && request.getLostReportId().equals(request.getFoundReportId())) {
            errors.put("foundReportId", "Lost and found report IDs must be different.");
        }
        return errors;
    }

    private ResponseEntity<ReportApiError> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ReportApiError("UNAUTHORIZED", "Valid service authentication is required.", Map.of()));
    }

    private ResponseEntity<ReportApiError> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ReportApiError("NOT_FOUND", "The requested report was not found.", Map.of()));
    }

    private ReportApiError validationError(Map<String, String> fieldErrors) {
        return new ReportApiError("VALIDATION_ERROR", "Check the highlighted fields.", fieldErrors);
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
