package lk.nsbm.returntrail.matching.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
public record SimilarityRequest(@NotNull @Valid Item source, @NotEmpty @Size(max=50) List<@Valid Item> candidates) {
 public record Item(@NotBlank String reportId, @NotBlank String itemName, @NotBlank String category, String description,
                    @Size(max=Item.MAX_PHOTOS) List<@NotNull Photo> photos) {
  /** Separators that join several items in one report name, e.g. "wallet and phone", "keys, ID card & umbrella". */
  private static final Pattern ITEM_SEPARATOR = Pattern.compile("\\s+and\\s+|\\s*[,;&+\\n]\\s*", Pattern.CASE_INSENSITIVE);
  /** Upper bound on parts per report, so one report cannot trigger an unbounded number of Gemini calls. */
  static final int MAX_PARTS = 5;
  /** Upper bound on photos per report, for the same reason. */
  public static final int MAX_PHOTOS = 3;

  public Item {
   photos = photos == null ? List.of() : photos;
  }

  /** Text-only item, as used before photos were supported. */
  public Item(String reportId, String itemName, String category, String description) {
   this(reportId, itemName, category, description, List.of());
  }

  public String text() { return "Item: "+itemName.trim()+"\nCategory: "+category.trim()+"\nDescription: "+(description==null?"":description.trim()); }

  /** The report text plus what the photos show, e.g. "Photo: a black leather wallet with red stitching". */
  public String textWithPhotos(List<String> photoDescriptions) {
   var sb = new StringBuilder(text());
   for (var d : photoDescriptions) sb.append("\nPhoto: ").append(d);
   return sb.toString();
  }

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

 /**
  * A report photo sent inline: PNG or JPEG, base64-encoded, at most 1 MiB (the Reports service's own limit).
  * An invalid photo makes the whole request a 400.
  */
 public record Photo(String mimeType, String data) {
  public static final int MAX_BYTES = 1024 * 1024;
  private static final Set<String> TYPES = Set.of("image/png", "image/jpeg");

  public Photo {
   if (mimeType == null || !TYPES.contains(mimeType)) throw new IllegalArgumentException("photo mimeType must be image/png or image/jpeg");
   if (data == null || data.isBlank()) throw new IllegalArgumentException("photo data is required");
   if (data.length() > (MAX_BYTES / 3 + 1) * 4) throw new IllegalArgumentException("photo must be 1 MiB or smaller");
   byte[] bytes = Base64.getDecoder().decode(data); // throws IllegalArgumentException when not base64
   if (bytes.length == 0 || bytes.length > MAX_BYTES) throw new IllegalArgumentException("photo must be 1 MiB or smaller");
  }
 }
}
