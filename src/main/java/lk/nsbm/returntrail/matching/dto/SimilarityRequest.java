package lk.nsbm.returntrail.matching.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public record SimilarityRequest(@NotNull @Valid Item source, @NotEmpty @Size(max=50) List<@Valid Item> candidates) {
 public record Item(@NotBlank String reportId, @NotBlank String itemName, @NotBlank String category, String description) {
  public String text() { return "Item: "+itemName.trim()+"\nCategory: "+category.trim()+"\nDescription: "+(description==null?"":description.trim()); }
 }
}
