package jejeyiya.mopl.content.content.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record ReviewUpdateRequest(
    @Pattern(regexp = "(?s).*\\S.*") String text,
    @DecimalMin("1") @DecimalMax("5") BigDecimal rating
) {
    @JsonIgnore
    @AssertTrue(message = "평점은 정수여야 합니다.")
    public boolean isRatingInteger() {
        return rating == null || rating.stripTrailingZeros().scale() <= 0;
    }
}
