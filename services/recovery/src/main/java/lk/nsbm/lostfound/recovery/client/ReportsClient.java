package lk.nsbm.lostfound.recovery.client;

/** What Recovery needs from the Reports service. */
public interface ReportsClient {

    /**
     * Closes the linked lost and found reports in one step. Repeating a successful
     * call for the same recovery is safe.
     *
     * @throws org.springframework.web.server.ResponseStatusException 409 if another
     *         recovery already closed a report, 503 if Reports cannot confirm the closure
     */
    void closeReports(String recoveryId, String lostReportId, String foundReportId);
}
