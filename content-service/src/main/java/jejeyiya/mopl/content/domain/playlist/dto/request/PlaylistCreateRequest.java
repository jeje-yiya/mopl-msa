package jejeyiya.mopl.content.domain.playlist.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.CodePointLength;

public record PlaylistCreateRequest(

        @CodePointLength(max = 150, message = "제목은 최대 150자까지 입력 가능합니다.")
        @NotBlank(message = "제목은 필수값입니다.")
        String title,

        @CodePointLength(max = 500, message = "설명은 최대 500자까지 입력 가능합니다.")
        @NotBlank(message = "설명은 필수값입니다.")
        String description
) {
}
