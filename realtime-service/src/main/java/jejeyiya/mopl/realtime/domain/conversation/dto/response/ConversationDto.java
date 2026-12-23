package jejeyiya.mopl.realtime.domain.conversation.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(requiredProperties = {"id", "with", "lastestMessage", "hasUnread"})
public record ConversationDto(UUID id, UserSummary with,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) DirectMessageDto lastestMessage,
        boolean hasUnread) {

    @Schema(requiredProperties = {"userId", "name"})
    public record UserSummary(UUID userId, String name, String profileImageUrl) {}

    @Schema(requiredProperties = {"id", "conversationId", "createdAt", "sender", "receiver", "content"})
    public record DirectMessageDto(UUID id, UUID conversationId, Instant createdAt,
            UserSummary sender, UserSummary receiver, String content) {}
}
