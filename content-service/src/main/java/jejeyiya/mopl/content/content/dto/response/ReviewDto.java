package jejeyiya.mopl.content.content.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ReviewDto(
    UUID id,
    UUID contentId,
    UserSummary author,
    String text,
    BigDecimal rating
) {
}
