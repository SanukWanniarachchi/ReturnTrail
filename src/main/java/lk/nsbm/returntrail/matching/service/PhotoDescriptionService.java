package lk.nsbm.returntrail.matching.service;

import lk.nsbm.returntrail.matching.dto.SimilarityRequest.Item;
import lk.nsbm.returntrail.matching.dto.SimilarityRequest.Photo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Turns report photos into text descriptions, caching them by a hash of the image so each photo is described once. */
@Service
public class PhotoDescriptionService {
    private final GeminiVisionClient vision;
    private final Map<String, String> cache;

    public PhotoDescriptionService(GeminiVisionClient vision, @Value("${embedding.cache-size}") int limit) {
        if (limit < 1) throw new IllegalStateException("EMBEDDING_CACHE_SIZE must be at least 1");
        this.vision = vision;
        this.cache = Collections.synchronizedMap(new LinkedHashMap<>(16, .75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > limit; }
        });
    }

    /** Descriptions of the item's photos, in order; empty when it has none or photo matching is off. */
    public List<String> describe(Item item) {
        if (item.photos().isEmpty() || !vision.enabled()) return List.of();
        return item.photos().stream().map(this::describe).distinct().toList();
    }

    String describe(Photo photo) {
        var key = hash(photo);
        var found = cache.get(key);
        if (found != null) return found;
        var description = vision.describe(photo);
        cache.put(key, description);
        return description;
    }

    private static String hash(Photo photo) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(photo.mimeType().getBytes(StandardCharsets.UTF_8));
            digest.update(photo.data().getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
