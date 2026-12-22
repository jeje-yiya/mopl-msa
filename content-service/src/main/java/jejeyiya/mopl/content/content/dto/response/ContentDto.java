package jejeyiya.mopl.content.content.dto.response;

import jejeyiya.mopl.content.content.entity.ContentType;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record ContentDto(
    UUID id,
    ContentType type,
    String title,
    String description,
    String thumbnailUrl,
    Set<String> tags,
    BigDecimal averageRating,
    long reviewCount,
    long watcherCount
) {
}
