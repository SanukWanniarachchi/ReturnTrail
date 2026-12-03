package lk.nsbm.lostfound.reports.dto;

public class VerifyResetOtpResponse {

    private String resetToken;
    private String message;

    public VerifyResetOtpResponse(String resetToken, String message) {
        this.resetToken = resetToken;
        this.message = message;
    }

    public String getResetToken() {
        return resetToken;
    }

    public String getMessage() {
        return message;
    }
}
