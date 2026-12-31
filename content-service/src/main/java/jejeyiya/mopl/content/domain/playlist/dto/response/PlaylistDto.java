package jejeyiya.mopl.content.domain.playlist.dto.response;

import jejeyiya.mopl.content.domain.content.dto.response.ContentSummary;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PlaylistDto(
        UUID id,
        UserSummary owner,
        String title,
        String description,
        LocalDateTime updatedAt,
        long subscriberCount,
        boolean subscribedByMe,
        List<ContentSummary> contents
) {
}
