package jejeyiya.mopl.content.domain.playlist.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class PlaylistNotFoundException extends PlaylistException {
    public PlaylistNotFoundException(UUID id) {
        super(ErrorCode.PLAYLIST_NOT_FOUND, Map.of("playlistId", id.toString()));
    }
}
