package lk.nsbm.lostfound.reports.dto;

/** The signed-in student's own account details. Never includes the password hash. */
public record ProfileResponse(String id, String displayName, String studentId, String studentEmail) {
}
