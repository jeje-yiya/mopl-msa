package jejeyiya.mopl.content.domain.playlist.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;

import java.util.Map;

public abstract class PlaylistException extends MoplException {

    protected PlaylistException(ErrorCode errorCode, Map<String, String> details) {
        super(errorCode, details);
    }

    protected PlaylistException(ErrorCode errorCode, Map<String, String> details, Throwable cause) {
        super(errorCode, details, cause);
    }
}
