package lk.nsbm.lostfound.reports.dto;

/**
 * PATCH /api/auth/me. Send displayName, studentEmail, or both. A missing field is left unchanged.
 */
public class UpdateProfileRequest {

    private String displayName;
    private String studentEmail;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }
}
