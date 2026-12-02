package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReportsControllerTest {

    private MockMvc mockMvc;

    private static final String PHOTO_1 =
            "\"2729c1fa-2629-4245-ae83-2de39f12017a\"";

    private static final String PHOTO_2 =
            "\"3cea7e63-92cd-4507-9887-710973a7d179\"";

    private static final String PHOTO_3 =
            "\"72656337-1235-4e1e-8952-834a62aaa798\"";

    private static final String PHOTO_4 =
            "\"12345678-1234-1234-1234-123456789012\"";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ReportsController())
                .build();
    }

    private String createJson(String reportType, String photoIds) {
        return """
                {
                    "itemName": "Black earbuds",
                    "reportType": "%s",
                    "category": "ELECTRONICS",
                    "campusLocation": "Student Centre",
                    "occurredAt": "2026-11-30T13:30:00+05:30",
                    "description": "Near the entrance",
                    "photoIds": [%s]
                }
                """.formatted(reportType, photoIds);
    }

    @Test
    void acceptsLostReportWithoutPhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("LOST", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validated").value(true));
    }

    @Test
    void acceptsFoundReportWithTwoPhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND",
                                PHOTO_1 + "," + PHOTO_2)))
                .andExpect(status().isOk());
    }

    @Test
    void acceptsFoundReportWithThreePhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND",
                                PHOTO_1 + "," + PHOTO_2 + "," + PHOTO_3)))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsFoundReportWithoutPhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsFoundReportWithOnePhoto() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND", PHOTO_1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsFoundReportWithFourPhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND",
                                PHOTO_1 + "," + PHOTO_2 + ","
                                        + PHOTO_3 + "," + PHOTO_4)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsDuplicatePhotos() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND",
                                PHOTO_1 + "," + PHOTO_1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsInvalidReportType() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("INVALID", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reportType").exists());
    }

    @Test
    void rejectsEmptyItemName() throws Exception {

        String json = createJson("LOST", "")
                .replace("Black earbuds", "");

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.itemName").exists());
    }

    @Test
    void rejectsInvalidCategory() throws Exception {

        String json = createJson("LOST", "")
                .replace("ELECTRONICS", "INVALID");

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.category").exists());
    }

    @Test
    void rejectsInvalidPhotoId() throws Exception {

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("LOST", "\"invalid-id\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }
}
