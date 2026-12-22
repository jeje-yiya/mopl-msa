package jejeyiya.mopl.content.content.dto;

import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Set;

public record ExternalContentCandidate(
    ContentSource source,
    ContentType type,
    String externalId,
    String title,
    String description,
    String thumbnailUrl,
    Set<String> tags
) {
    public ExternalContentCandidate {
        description = description == null ? "" : description;
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }
}
