package lk.nsbm.lostfound.reports.dto;

public class RegisterResponse {

    private String id;
    private String displayName;

    public RegisterResponse(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}

