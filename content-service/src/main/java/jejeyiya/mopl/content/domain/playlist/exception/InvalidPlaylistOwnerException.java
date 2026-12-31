package jejeyiya.mopl.content.domain.playlist.exception;

import java.util.Map;
import jejeyiya.mopl.content.global.exception.ErrorCode;

public final class InvalidPlaylistOwnerException extends PlaylistException {

    public InvalidPlaylistOwnerException() {
        super(ErrorCode.INVALID_PLAYLIST_OWNER, Map.of());
    }
}
