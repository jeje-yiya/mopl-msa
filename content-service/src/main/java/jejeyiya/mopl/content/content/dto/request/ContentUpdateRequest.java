package jejeyiya.mopl.content.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record ContentUpdateRequest(
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\S.*")
    String title,

    @Pattern(regexp = "(?s).*\\S.*")
    String description,

    Set<@NotBlank @Size(max = 100) String> tags
) {
}
