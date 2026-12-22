package jejeyiya.mopl.content.content.repository;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public record CursorSlice<T>(
    List<T> data,
    String nextCursor,
    UUID nextIdAfter,
    boolean hasNext,
    long totalCount
) {

    public static <T> CursorSlice<T> from(
        List<T> fetched,
        int limit,
        long totalCount,
        Function<T, String> cursorExtractor,
        Function<T, UUID> idExtractor
    ) {
        boolean hasNext = fetched.size() > limit;

        List<T> data = List.copyOf(
            fetched.subList(0, Math.min(fetched.size(), limit))
        );

        T last = hasNext ? data.get(data.size() - 1) : null;

        return new CursorSlice<>(
            data,
            last != null ? cursorExtractor.apply(last) : null,
            last != null ? idExtractor.apply(last) : null,
            hasNext,
            totalCount
        );
    }
}
