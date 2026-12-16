package lk.nsbm.returntrail.matching;

import lk.nsbm.returntrail.matching.config.GeminiConfig;
import lk.nsbm.returntrail.matching.service.GeminiEmbeddingClient;
import lk.nsbm.returntrail.matching.service.MatchingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;



@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
@EnabledIfEnvironmentVariable(named = "GEMINI_EMBEDDING_MODEL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "GEMINI_EMBEDDING_DIMENSIONS", matches = "\\d+")
class LiveGeminiAccuracyTest {

    @Test void geminiBeatsTextMatchingAndSuggestsBounds() {
        var client = new GeminiEmbeddingClient(new GeminiConfig(
                System.getenv("GEMINI_API_KEY"), System.getenv("GEMINI_EMBEDDING_MODEL"),
                Integer.parseInt(System.getenv("GEMINI_EMBEDDING_DIMENSIONS"))));
        var vectors = new HashMap<String, List<Double>>();
        var cosines = new ArrayList<Double>();
        for (var p : AccuracyEvaluator.PAIRS) {
            var a = vectors.computeIfAbsent(p.a().text(), client::embed);
            var b = vectors.computeIfAbsent(p.b().text(), client::embed);
            cosines.add(MatchingService.cosine(a, b));
        }
        var report = AccuracyEvaluator.evaluate(cosines);
        System.out.println(report);
        for (int i = 0; i < cosines.size(); i++) {
            var p = AccuracyEvaluator.PAIRS.get(i);
            System.out.printf(Locale.ROOT, "  %-9s %.3f  %s | %s%n", p.same() ? "same" : "different",
                    cosines.get(i), p.a().itemName(), p.b().itemName());
        }
        assertTrue(report.bestCorrect() > Math.max(report.exact(), report.contains()),
                "embeddings should beat text matching on reworded items");
    }
}
