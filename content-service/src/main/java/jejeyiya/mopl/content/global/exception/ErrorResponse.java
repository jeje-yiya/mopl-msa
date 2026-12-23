package jejeyiya.mopl.content.global.exception;

import java.util.Map;
import java.util.Objects;

public record ErrorResponse(
        String exceptionName,
        String message,
        Map<String, String> details
) {

    public ErrorResponse {
        Objects.requireNonNull(exceptionName, "예외 이름은 필수입니다");
        Objects.requireNonNull(message, "오류 메시지는 필수입니다");
        details = details == null ? Map.of() : Map.copyOf(details);
    }

    public static ErrorResponse from(ErrorCode errorCode) {
        if (errorCode.getHttpStatus().is5xxServerError()) {
            return internalError();
        }
        return new ErrorResponse(
                errorCode.name(),
                errorCode.getMessage(),
                Map.of()
        );
    }

    public static ErrorResponse from(MoplException exception) {
        if (exception.getErrorCode().getHttpStatus().is5xxServerError()) {
            return internalError();
        }
        return new ErrorResponse(
                exception.getErrorCode().name(),
                exception.getMessage(),
                exception.getDetails()
        );
    }

    public static ErrorResponse internalError() {
        return new ErrorResponse("Exception", ErrorCode.INTERNAL_SERVER_ERROR.getMessage(), Map.of());
    }
}
