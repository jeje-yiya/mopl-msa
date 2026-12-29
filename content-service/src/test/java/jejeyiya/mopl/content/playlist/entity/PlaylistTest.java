package jejeyiya.mopl.content.playlist.entity;

import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.domain.playlist.exception.InvalidPlaylistAttributeValueException;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("플레이리스트 엔티티 테스트")
public class PlaylistTest {

    private final UUID ownerId = UUID.randomUUID();

    @Test
    @DisplayName("소유자 아이디와 제목, 설명으로 플레이리스트를 생성할 수 있다.")
    void 플레이리스트_생성() {
        // given
        String title = "나중에 볼 동영상";
        String description = "동영상을 나중에 볼 동영상 플레이리스트에 추가해 두면 언제든 간편하게 동영상을 찾아 볼 수 있습니다.";

        // when
        Playlist playlist = Playlist.create(ownerId, title, description);

        // then
        assertAll(
                () -> assertEquals(ownerId, playlist.getOwnerId()),
                () -> assertEquals(title, playlist.getTitle()),
                () -> assertEquals(description, playlist.getDescription())
        );
    }

    @Test
    @DisplayName("소유자 아이디가 없으면 플레이리스트는 생성할 수 없다.")
    void 소유자_필수값_검증() {
        assertThrows(NullPointerException.class, () -> Playlist.create(null, "제목", "설명"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n", "\u3000"})
    @DisplayName("제목과 설명이 누락되거나 공백뿐이라면 해당 필드의 필수값 오류를 반환한다.")
    void 제목_설명_필수값_검증(String value) {
        assertAll(
                () -> assertInvalid(value, "설명", Map.of("fieldName", "title", "reason", "입력 필수")),
                () -> assertInvalid("제목", value, Map.of("fieldName", "description", "reason", "입력 필수"))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"가", "▶️"})
    @DisplayName("하나의 코드 포인트라도 제목과 설명의 길이 제한을 초과하면 해당 필드와 최대 길이를 반환한다.")
    void 제목_설명_길이_초과_검증(String character) {
        assertAll(
                () -> assertInvalid(character.repeat(151), "설명", Map.of("fieldName", "title", "maxLength", "150", "reason", "최대 길이 초과")),
                () -> assertInvalid("제목", character.repeat(501), Map.of("fieldName", "description", "maxLength", "500", "reason", "최대 길이 초과"))
        );
    }

    @Test
    @DisplayName("이모지 표현 선택자도 별도의 코드 포인트로 계산해 최대 길이를 검증한다.")
    void 복합_이모지_길이_검증() {
        String description = "🎞\uFE0F".repeat(250);

        assertEquals(description, Playlist.create(ownerId, "제목", description).getDescription());
        assertInvalid("제목", description + "가", Map.of("fieldName", "description", "maxLength", "500", "reason", "최대 길이 초과"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"가", "🎶"})
    @DisplayName("플레이리스트의 제목과 설명은 각각 최대 150, 500 코드 포인트까지 허용된다.")
    void 제목_설명_최대_길이_허용(String character) {
        // given
        String title = character.repeat(150);
        String description = character.repeat(500);

        // when
        Playlist playlist = Playlist.create(ownerId, title, description);

        // then
        assertAll(
                () -> assertEquals(title, playlist.getTitle()),
                () -> assertEquals(description, playlist.getDescription())
        );
    }

    @Test
    @DisplayName("요청자의 아이디가 플레이리스트 소유자의 아이디와 일치하면 true를 반환한다.")
    void 플레이리스트_소유자_일치_검증() {
        // given
        Playlist playlist = Playlist.create(ownerId, "제목", "설명");

        // when
        boolean owner = playlist.isOwnedBy(UUID.fromString(ownerId.toString()));

        // then
        assertThat(owner).isTrue();
    }

    @Test
    @DisplayName("요청자의 아이디가 플레이리스트 소유자의 아이디와 일치하지 않으면 false를 반환한다.")
    void 플레이리스트_소유자_불일치_검증() {
        // given
        Playlist playlist = Playlist.create(ownerId, "제목", "설명");
        UUID anotherUserId = UUID.randomUUID();

        // when
        boolean owner = playlist.isOwnedBy(anotherUserId);

        // then
        assertThat(owner).isFalse();
    }

    private void assertInvalid(String title, String description, Map<String, String> details) {

        InvalidPlaylistAttributeValueException exception = assertThrows(InvalidPlaylistAttributeValueException.class, () -> Playlist.create(ownerId, title, description));

        assertAll(
                () -> assertEquals(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID, exception.getErrorCode()),
                () -> assertEquals(details, exception.getDetails())
        );
    }
}
