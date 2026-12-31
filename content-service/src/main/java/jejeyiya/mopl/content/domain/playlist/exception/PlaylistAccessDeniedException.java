package jejeyiya.mopl.content.domain.playlist.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class PlaylistAccessDeniedException extends PlaylistException {
    public PlaylistAccessDeniedException(UUID playlistId) {
        super(ErrorCode.PLAYLIST_ACCESS_DENIED, Map.of("playlistId", playlistId.toString()));
    }
}
