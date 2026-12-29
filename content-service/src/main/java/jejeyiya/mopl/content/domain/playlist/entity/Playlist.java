package jejeyiya.mopl.content.domain.playlist.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jejeyiya.mopl.content.domain.playlist.exception.InvalidPlaylistAttributeValueException;
import jejeyiya.mopl.content.global.entity.UpdatedAtEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "playlists")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Playlist extends UpdatedAtEntity {

    private static final int MAX_TITLE_LENGTH = 150;
    private static final int MAX_DESCRIPTION_LENGTH = 500;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(length = MAX_TITLE_LENGTH, nullable = false)
    private String title;

    @Column(length = MAX_DESCRIPTION_LENGTH, nullable = false)
    private String description;

    private Playlist(UUID ownerId, String title, String description) {
        this.ownerId = Objects.requireNonNull(ownerId, "플레이리스트 소유자 ID는 필수입니다.");
        this.title = validateText(title, MAX_TITLE_LENGTH, "title");
        this.description = validateText(description, MAX_DESCRIPTION_LENGTH, "description");
    }

    public static Playlist create(UUID ownerId, String title, String description) {
        return new Playlist(ownerId, title, description);
    }

    private static String validateText(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidPlaylistAttributeValueException(fieldName);
        }

        // MySQL VARCHAR의 문자 길이 제한에 맞춰 유니코드 코드 포인트 수를 검증한다.
        if (value.codePointCount(0, value.length()) > maxLength) {
            throw new InvalidPlaylistAttributeValueException(fieldName, maxLength);
        }

        return value;
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerId.equals(userId);
    }
}
