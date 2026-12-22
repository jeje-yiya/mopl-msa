package jejeyiya.mopl.content.content.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jejeyiya.mopl.content.content.dto.SortDirection;
import java.util.List;
import java.util.UUID;

public record ContentSearchRequest(
    @Pattern(regexp = "movie|tvSeries|sport") String typeEqual,
    String keywordLike,
    List<String> tagsIn,
    String cursor,
    UUID idAfter,
    @NotNull @Min(1) @Max(100) Integer limit,
    @NotNull SortDirection sortDirection,
    @NotNull @Pattern(regexp = "createdAt|watcherCount|rate") String sortBy
) {
}
