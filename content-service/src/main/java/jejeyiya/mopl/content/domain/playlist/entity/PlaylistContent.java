package jejeyiya.mopl.content.domain.playlist.entity;

import jakarta.persistence.*;
import jejeyiya.mopl.content.global.entity.CreatedAtEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Table(
        name = "playlist_contents",
        uniqueConstraints = @UniqueConstraint(
                name = PlaylistContent.UNIQUE_CONSTRAINT,
                columnNames = {"playlist_id", "content_id"}
        ),
        indexes = @Index(name = "idx_playlist_contents_content", columnList = "content_id")
)
public class PlaylistContent extends CreatedAtEntity {

    public static final String UNIQUE_CONSTRAINT = "uk_playlist_contents_playlist_content";

    // 플레이리스트 소유권 확인을 위해 플레이리스트를 연관관계로 참조한다.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "playlist_id", nullable = false, updatable = false)
    private Playlist playlist;

    // 콘텐츠 추가 시 콘텐츠 상세 정보까지 조회하지 않으므로 식별자만 보관한다.
    @Column(name = "content_id", nullable = false, updatable = false)
    private UUID contentId;

    private PlaylistContent(Playlist playlist, UUID contentId) {
        this.playlist = Objects.requireNonNull(playlist, "플레이리스트는 필수입니다.");
        this.contentId = Objects.requireNonNull(contentId, "플레이리스트에 포함된 콘텐츠 ID는 필수입니다.");
    }

    public static PlaylistContent add(Playlist playlist, UUID contentId) {
        return new PlaylistContent(playlist, contentId);
    }
}
