package lk.nsbm.returntrail.matching.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
public record SimilarityRequest(@NotNull @Valid Item source, @NotEmpty @Size(max=50) List<@Valid Item> candidates) {
 public record Item(@NotBlank String reportId, @NotBlank String itemName, @NotBlank String category, String description) {
  /** Separators that join several items in one report name, e.g. "wallet and phone", "keys, ID card & umbrella". */
  private static final Pattern ITEM_SEPARATOR = Pattern.compile("\\s+and\\s+|\\s*[,;&+\\n]\\s*", Pattern.CASE_INSENSITIVE);
  /** Upper bound on parts per report, so one report cannot trigger an unbounded number of Gemini calls. */
  static final int MAX_PARTS = 5;

  public String text() { return "Item: "+itemName.trim()+"\nCategory: "+category.trim()+"\nDescription: "+(description==null?"":description.trim()); }

  /**
   * The texts to embed for this report: the whole report, plus one text per item when the name lists several
   * items. A single embedding of "wallet and phone" lands between "wallet" and "phone" and matches neither well,
   * so each item is also compared on its own.
   */
  public List<String> texts() {
   var texts = new ArrayList<String>();
   texts.add(text());
   var names = Arrays.stream(ITEM_SEPARATOR.split(itemName.trim()))
           .map(String::trim).filter(n -> n.length() >= 2).distinct().limit(MAX_PARTS).toList();
   if (names.size() > 1)
    for (var name : names) texts.add(new Item(reportId, name, category, description).text());
   return texts;
  }
 }
}
