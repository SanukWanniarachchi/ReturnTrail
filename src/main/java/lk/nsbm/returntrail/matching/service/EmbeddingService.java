package lk.nsbm.returntrail.matching.service;
import lk.nsbm.returntrail.matching.dto.SimilarityRequest.Item;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;
@Service public class EmbeddingService {
 private final GeminiEmbeddingClient gemini; private final int limit;
 private final Map<String,List<Double>> cache;
 public EmbeddingService(GeminiEmbeddingClient gemini,@Value("${embedding.cache-size}") int limit) {
  if(limit<1) throw new IllegalStateException("EMBEDDING_CACHE_SIZE must be at least 1");
  this.gemini=gemini; this.limit=limit;
  cache=Collections.synchronizedMap(new LinkedHashMap<>(16,.75f,true){ protected boolean removeEldestEntry(Map.Entry<String,List<Double>> e){return size()>EmbeddingService.this.limit;} });
 }
 public List<Double> get(Item item) { return get(item.text()); }
 public List<Double> get(String text) { synchronized(cache){var found=cache.get(text); if(found!=null)return found;} var vector=gemini.embed(text); synchronized(cache){cache.put(text,vector);} return vector; }
}
