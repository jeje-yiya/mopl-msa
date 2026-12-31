package jejeyiya.mopl.content.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // CONTENT
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 콘텐츠입니다."),
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 리뷰입니다."),
    DUPLICATE_REVIEW(HttpStatus.BAD_REQUEST, "이미 작성한 리뷰가 있습니다."),
    REVIEW_ACCESS_DENIED(HttpStatus.FORBIDDEN, "리뷰에 대한 권한이 없습니다."),

    // PLAYLIST
    PLAYLIST_ATTRIBUTE_VALUE_INVALID(HttpStatus.BAD_REQUEST, "플레이리스트 속성이 올바르지 않습니다."),
    INVALID_PLAYLIST_OWNER(HttpStatus.INTERNAL_SERVER_ERROR, "플레이리스트 소유자 정보가 올바르지 않습니다."),
    PLAYLIST_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 플레이리스트입니다."),
    DUPLICATE_PLAYLIST_CONTENT(HttpStatus.BAD_REQUEST, "이미 플레이리스트에 존재하는 콘텐츠입니다."),
    PLAYLIST_ACCESS_DENIED(HttpStatus.FORBIDDEN, "플레이리스트에 대한 권한이 없습니다."),

    // GLOBAL/COMMON
    ADVISORY_LOCK_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "DB락 처리에 실패했습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus httpStatus;
    private final String message;
}
