package lk.nsbm.returntrail.matching;

import lk.nsbm.returntrail.matching.service.AiUnavailableException;
import lk.nsbm.returntrail.matching.service.GeminiEmbeddingClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.closeTo;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest(properties = {
        "gemini.api-key=test-key", "gemini.model=test-model", "gemini.dimensions=3",
        "internal.service-token=secret-token", "embedding.cache-size=100",
        "similarity.floor=0.25", "similarity.ceiling=0.80"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD) // embedding cache must not leak between tests
class MatchingApiTest {

    private static final String TOKEN = "secret-token";
    private static final String VALID_BODY = """
            {"source":{"reportId":"L1","itemName":"black wallet","category":"wallet","description":"leather"},
             "candidates":[
               {"reportId":"F1","itemName":"black wallet","category":"wallet","description":"leather"},
               {"reportId":"F2","itemName":"red umbrella","category":"umbrella"}]}""";

    @Autowired MockMvc mvc;
    @MockitoBean GeminiEmbeddingClient gemini;

    @BeforeEach
    void vectors() {
        when(gemini.embed(contains("black wallet"))).thenReturn(List.of(1.0, 0.0, 0.0));
        when(gemini.embed(contains("red umbrella"))).thenReturn(List.of(0.0, 1.0, 0.0));
    }

    private ResultActions call(String body, String token) throws Exception {
        var req = post("/api/similarity").contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) req.header("X-Internal-Service-Token", token);
        return mvc.perform(req);
    }

    // --- authentication ---

    @Test void missingTokenIsRejected() throws Exception {
        call(VALID_BODY, null).andExpect(status().isUnauthorized());
        verifyNoInteractions(gemini);
    }

    @Test void wrongTokenIsRejected() throws Exception {
        call(VALID_BODY, "wrong").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        verifyNoInteractions(gemini);
    }

    @Test void tokenIsCheckedBeforeValidation() throws Exception {
        call("{not json", null).andExpect(status().isUnauthorized());
        call("{\"candidates\":[]}", "wrong").andExpect(status().isUnauthorized());
    }

    // --- scoring ---

    @Test void identicalItemScores100AndUnrelatedItemScores0() throws Exception {
        call(VALID_BODY, TOKEN).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reportId").value("F1"))
                .andExpect(jsonPath("$[0].cosine", closeTo(1.0, 1e-9)))
                .andExpect(jsonPath("$[0].similarityScore", closeTo(100.0, 1e-9)))
                .andExpect(jsonPath("$[1].reportId").value("F2"))
                .andExpect(jsonPath("$[1].similarityScore", closeTo(0.0, 1e-9)));
    }

    @Test void reportWithTwoItemsMatchesEachItemFully() throws Exception {
        // the combined "black wallet and red umbrella" text embeds halfway between the two items
        when(gemini.embed(contains("Item: black wallet and red umbrella"))).thenReturn(List.of(0.7071, 0.7071, 0.0));
        call("""
             {"source":{"reportId":"L1","itemName":"black wallet and red umbrella","category":"wallet"},
              "candidates":[
                {"reportId":"F1","itemName":"black wallet","category":"wallet"},
                {"reportId":"F2","itemName":"red umbrella","category":"umbrella"}]}""", TOKEN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].similarityScore", closeTo(100.0, 1e-9)))
                .andExpect(jsonPath("$[1].similarityScore", closeTo(100.0, 1e-9)));
    }

    @Test void repeatedTextIsEmbeddedOnceThanksToCache() throws Exception {
        call(VALID_BODY, TOKEN).andExpect(status().isOk());
        call(VALID_BODY, TOKEN).andExpect(status().isOk());
        // source and F1 share identical text; F2 differs -> 2 distinct Gemini calls in total
        verify(gemini, times(2)).embed(anyString());
    }

    // --- validation ---

    @Test void missingSourceIsBadRequest() throws Exception {
        call("""
             {"candidates":[{"reportId":"F1","itemName":"x","category":"y"}]}""", TOKEN)
                .andExpect(status().isBadRequest());
    }

    @Test void emptyCandidatesIsBadRequest() throws Exception {
        call("""
             {"source":{"reportId":"L1","itemName":"x","category":"y"},"candidates":[]}""", TOKEN)
                .andExpect(status().isBadRequest());
    }

    @Test void blankItemNameIsBadRequest() throws Exception {
        call("""
             {"source":{"reportId":"L1","itemName":"  ","category":"y"},
              "candidates":[{"reportId":"F1","itemName":"x","category":"y"}]}""", TOKEN)
                .andExpect(status().isBadRequest());
    }

    @Test void moreThan50CandidatesIsBadRequest() throws Exception {
        var sb = new StringBuilder("{\"source\":{\"reportId\":\"L1\",\"itemName\":\"x\",\"category\":\"y\"},\"candidates\":[");
        for (int i = 0; i < 51; i++) sb.append(i == 0 ? "" : ",").append("{\"reportId\":\"F").append(i).append("\",\"itemName\":\"x\",\"category\":\"y\"}");
        call(sb.append("]}").toString(), TOKEN).andExpect(status().isBadRequest());
        verifyNoInteractions(gemini);
    }

    @Test void malformedJsonIsBadRequest() throws Exception {
        call("{not json", TOKEN).andExpect(status().isBadRequest());
    }

    // --- Gemini outage ---

    @Test void mismatchedVectorSizesReturn503() throws Exception {
        reset(gemini);
        when(gemini.embed(contains("black wallet"))).thenReturn(List.of(1.0, 0.0, 0.0));
        when(gemini.embed(contains("red umbrella"))).thenReturn(List.of(1.0, 0.0));
        call(VALID_BODY, TOKEN).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
    }

    @Test void geminiOutageReturns503AiUnavailable() throws Exception {
        reset(gemini);
        when(gemini.embed(anyString())).thenThrow(new AiUnavailableException());
        call(VALID_BODY, TOKEN)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
    }
}
