package jejeyiya.mopl.content.domain.content.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class ContentNotFoundException extends ContentException {

    public ContentNotFoundException(UUID contendId) {
        super(ErrorCode.CONTENT_NOT_FOUND, Map.of("contentId", contendId.toString()));
    }

}
