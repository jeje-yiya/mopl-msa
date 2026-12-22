package jejeyiya.mopl.content.content.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record ReviewCreateRequest(
    @NotNull UUID contentId,
    @NotBlank String text,
    @NotNull @DecimalMin("1") @DecimalMax("5") BigDecimal rating
) {
    @JsonIgnore
    @AssertTrue(message = "평점은 정수여야 합니다.")
    public boolean isRatingInteger() {
        return rating == null || rating.stripTrailingZeros().scale() <= 0;
    }
}
