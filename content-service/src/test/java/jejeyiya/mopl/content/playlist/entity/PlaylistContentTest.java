package jejeyiya.mopl.content.playlist.entity;

import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.domain.playlist.entity.PlaylistContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("플레이리스트 콘텐츠 엔티티 테스트")
public class PlaylistContentTest {

    @Test
    @DisplayName("플레이리스트와 콘텐츠 아이디로 콘텐츠를 추가할 수 있다.")
    void 플레이리스트_콘텐츠_생성() {
        // given
        Playlist playlist = Playlist.create(UUID.randomUUID(), "나중에 볼 동영상", "동영상을 나중에 볼 동영상 플레이리스트에 추가해 두면 언제든 간편하게 동영상을 찾아 볼 수 있습니다.");
        UUID contentId = UUID.randomUUID();

        // when
        PlaylistContent playlistContent = PlaylistContent.add(playlist, contentId);

        // then
        assertAll(
                () -> assertSame(playlist, playlistContent.getPlaylist()),
                () -> assertEquals(contentId, playlistContent.getContentId())
        );
    }

    @Test
    @DisplayName("플레이리스트와 콘텐츠 아이디 중 하나라도 null이라면 콘텐츠는 추가할 수 없다.")
    void 플레이리스트_콘텐츠_필수값_검증() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> PlaylistContent.add(null, UUID.randomUUID())),
                () -> assertThrows(NullPointerException.class, () -> PlaylistContent.add(Playlist.create(UUID.randomUUID(), "제목", "설명"), null))
        );
    }
}
