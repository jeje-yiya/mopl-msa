package jejeyiya.mopl.content.domain.playlist.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class DuplicatePlaylistContentException extends PlaylistException {

    public DuplicatePlaylistContentException(UUID playlistId, UUID contentId, Throwable cause) {
        super(
                ErrorCode.DUPLICATE_PLAYLIST_CONTENT,
                Map.of("playlistId", playlistId.toString(), "contentId", contentId.toString()),
                cause
        );
    }
}
