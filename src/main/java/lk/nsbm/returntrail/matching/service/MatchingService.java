package lk.nsbm.returntrail.matching.service;

import lk.nsbm.returntrail.matching.dto.SimilarityRequest;
import lk.nsbm.returntrail.matching.dto.SimilarityResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MatchingService {
    private final EmbeddingService embeddings;
    private final PhotoDescriptionService photos;
    private final double floor, ceiling;

    public MatchingService(EmbeddingService embeddings, PhotoDescriptionService photos,
                           @Value("${similarity.floor}") double floor,
                           @Value("${similarity.ceiling}") double ceiling) {
        if (floor < -1 || floor > 1 || ceiling < -1 || ceiling > 1)
            throw new IllegalStateException("SIMILARITY_FLOOR and SIMILARITY_CEILING must be between -1 and 1");
        if (floor >= ceiling)
            throw new IllegalStateException("SIMILARITY_FLOOR must be lower than SIMILARITY_CEILING");
        this.embeddings = embeddings;
        this.photos = photos;
        this.floor = floor;
        this.ceiling = ceiling;
    }

    public List<SimilarityResult> score(SimilarityRequest request) {
        var source = embed(request.source());
        return request.candidates().stream().map(item -> {
            // a report may list several items ("wallet and phone"): score by the best-matching pair of parts
            double cosine = Double.NEGATIVE_INFINITY;
            for (var candidate : embed(item))
                for (var part : source) {
                    // vectors of different length mean Gemini returned something unexpected: treat as AI failure
                    if (candidate.size() != part.size()) throw new AiUnavailableException();
                    cosine = Math.max(cosine, cosine(part, candidate));
                }
            return new SimilarityResult(item.reportId(), cosine, scale(cosine));
        }).toList();
    }

    /**
     * One vector per text of the report. When the report has photos, one more text is added: the report text plus
     * what Gemini sees in the photos. Scores use the best pair, so a photo can only raise a match, never lower it,
     * and a report without photos is still compared on its text alone.
     */
    private List<List<Double>> embed(SimilarityRequest.Item item) {
        var texts = new java.util.ArrayList<>(item.texts());
        var descriptions = photos.describe(item);
        if (!descriptions.isEmpty()) texts.add(item.textWithPhotos(descriptions));
        return texts.stream().map(embeddings::get).toList();
    }

    /** similarityScore = (cosine - floor) / (ceiling - floor) * 100, limited to 0-100. */
    double scale(double cosine) {
        return Math.max(0, Math.min(100, (cosine - floor) / (ceiling - floor) * 100));
    }

    public static double cosine(List<Double> a, List<Double> b) {
        if (a.size() != b.size()) throw new IllegalStateException("Embedding dimensions do not match");
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return normA == 0 || normB == 0 ? 0 : dot / Math.sqrt(normA * normB);
    }
}
