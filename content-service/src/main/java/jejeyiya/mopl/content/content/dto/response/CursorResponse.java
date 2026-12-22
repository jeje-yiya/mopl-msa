package jejeyiya.mopl.content.content.dto.response;

import jejeyiya.mopl.content.content.dto.SortDirection;
import java.util.List;
import java.util.UUID;

public record CursorResponse<T>(
    List<T> data,
    String nextCursor,
    UUID nextIdAfter,
    boolean hasNext,
    long totalCount,
    String sortBy,
    SortDirection sortDirection
) {
}
