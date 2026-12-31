package jejeyiya.mopl.content.domain.playlist.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;

import java.util.Map;

public final class InvalidPlaylistAttributeValueException extends PlaylistException {

    public InvalidPlaylistAttributeValueException(String fieldName) {
        super(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID, Map.of("fieldName", fieldName, "reason", "입력 필수"));
    }

    public InvalidPlaylistAttributeValueException(String fieldName, int maxLength) {
        super(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID, Map.of("fieldName", fieldName, "maxLength", String.valueOf(maxLength), "reason", "최대 길이 초과"));
    }
}
