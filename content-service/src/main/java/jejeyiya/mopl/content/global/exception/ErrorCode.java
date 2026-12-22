package jejeyiya.mopl.content.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 콘텐츠입니다."),
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 리뷰입니다."),
    DUPLICATE_REVIEW(HttpStatus.BAD_REQUEST, "이미 작성한 리뷰가 있습니다."),
    REVIEW_ACCESS_DENIED(HttpStatus.FORBIDDEN, "리뷰에 대한 권한이 없습니다.");

    private final HttpStatus httpStatus;
    private final String message;
}
