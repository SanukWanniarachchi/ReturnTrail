package lk.nsbm.lostfound.reports.report;

public class ReturnReportsRequest {

    private String recoveryId;
    private String lostReportId;
    private String foundReportId;

    public String getRecoveryId() {
        return recoveryId;
    }

    public void setRecoveryId(String recoveryId) {
        this.recoveryId = recoveryId;
    }

    public String getLostReportId() {
        return lostReportId;
    }

    public void setLostReportId(String lostReportId) {
        this.lostReportId = lostReportId;
    }

    public String getFoundReportId() {
        return foundReportId;
    }

    public void setFoundReportId(String foundReportId) {
        this.foundReportId = foundReportId;
    }
}
