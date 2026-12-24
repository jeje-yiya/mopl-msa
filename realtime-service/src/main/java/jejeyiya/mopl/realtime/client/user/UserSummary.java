package jejeyiya.mopl.realtime.client.user;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(requiredProperties = {"userId", "name"})
public record UserSummary(UUID userId, String name, String profileImageUrl) {}
