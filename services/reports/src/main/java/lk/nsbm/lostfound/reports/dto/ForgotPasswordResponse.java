package lk.nsbm.lostfound.reports.dto;

public class ForgotPasswordResponse {

    private String message;

    public ForgotPasswordResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
