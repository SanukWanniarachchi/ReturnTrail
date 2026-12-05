package lk.nsbm.lostfound.reports.report;

import java.util.Map;

public record ReportApiError(String code, String message, Map<String, String> fieldErrors) {
}
