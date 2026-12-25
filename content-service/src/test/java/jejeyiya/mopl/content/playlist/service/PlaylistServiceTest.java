package jejeyiya.mopl.content.playlist.service;

import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.domain.playlist.exception.InvalidPlaylistAttributeValueException;
import jejeyiya.mopl.content.domain.playlist.exception.InvalidPlaylistOwnerException;
import jejeyiya.mopl.content.domain.playlist.mapper.PlaylistMapper;
import jejeyiya.mopl.content.domain.playlist.repository.PlaylistRepository;
import jejeyiya.mopl.content.domain.playlist.service.impl.PlaylistServiceImpl;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@DisplayName("플레이리스트 서비스 테스트")
@ExtendWith(MockitoExtension.class)
class PlaylistServiceTest {

    @Mock
    private PlaylistRepository playlistRepository;

    private PlaylistServiceImpl playlistService;

    private final UserSummary owner = new UserSummary(UUID.randomUUID(), "우디", null);
    private final PlaylistCreateRequest request = new PlaylistCreateRequest("재미있게 본 콘텐츠", "재미있게 본 애니메이션");

    @BeforeEach
    void setUp() {
        playlistService = new PlaylistServiceImpl(playlistRepository, Mappers.getMapper(PlaylistMapper.class));
    }

    @Test
    @DisplayName("요청한 제목과 설명으로 플레이리스트를 생성하고 그 결과와 초기값을 반환한다.")
    void 플레이리스트_생성() {
        // given
        UUID id = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.of(2026, 12, 24, 17, 0);
        Playlist persisted = Playlist.create(owner.userId(), request.title(), request.description());
        ReflectionTestUtils.setField(persisted, "id", id);
        ReflectionTestUtils.setField(persisted, "updatedAt", updatedAt);
        given(playlistRepository.save(any(Playlist.class))).willReturn(persisted);

        // when
        PlaylistDto result = playlistService.create(request, owner);

        // then
        ArgumentCaptor<Playlist> captor = ArgumentCaptor.forClass(Playlist.class);
        then(playlistRepository).should().save(captor.capture());
        Playlist captured = captor.getValue();
        assertThat(captured.getOwnerId()).isEqualTo(owner.userId());
        assertThat(captured.getTitle()).isEqualTo(request.title());
        assertThat(captured.getDescription()).isEqualTo(request.description());

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.updatedAt()).isEqualTo(updatedAt);
        assertThat(result.owner()).isEqualTo(owner);
        assertThat(result.title()).isEqualTo(request.title());
        assertThat(result.description()).isEqualTo(request.description());
        assertThat(result.subscriberCount()).isZero();
        assertThat(result.subscribedByMe()).isFalse();
        assertThat(result.contents()).isEmpty();
    }

    @Test
    @DisplayName("플레이리스트 생성 시 요청한 제목이 공백이면 이를 저장하지 않는다.")
    void 공백_제목_플레이리스트_생성_실패() {

        assertThatThrownBy(() -> playlistService.create(new PlaylistCreateRequest("   ", request.description()), owner))
                .isInstanceOf(InvalidPlaylistAttributeValueException.class);

        then(playlistRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("소유자 정보가 유효하지 않으면 플레이리스트를 저장하지 않는다.")
    void 잘못된_소유자의_플레이리스트_생성_실패() {

        assertThatThrownBy(() -> playlistService.create(request, new UserSummary(null, owner.name(), null)))
                .isInstanceOfSatisfying(InvalidPlaylistOwnerException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_PLAYLIST_OWNER));

        then(playlistRepository).shouldHaveNoInteractions();
    }
}
