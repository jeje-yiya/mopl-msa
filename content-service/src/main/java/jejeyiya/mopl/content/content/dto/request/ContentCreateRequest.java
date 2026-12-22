package jejeyiya.mopl.content.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Set;

public record ContentCreateRequest(
    @NotNull ContentType type,
    @NotBlank @Size(max = 255) String title,
    @NotBlank String description,
    @NotNull Set<@NotBlank @Size(max = 100) String> tags
) {
}
