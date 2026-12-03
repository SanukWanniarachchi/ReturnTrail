package lk.nsbm.lostfound.reports.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ForgotPasswordRequest {

    @NotBlank(message = "Student ID is required")
    @Pattern(regexp = "^\\d{5}$", message = "Student ID must contain exactly 5 digits")
    private String studentId;

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }
}
