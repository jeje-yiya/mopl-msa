package jejeyiya.mopl.content.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.validation.BindException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 공통 비즈니스 예외 처리
    @ExceptionHandler(MoplException.class)
    public ResponseEntity<ErrorResponse> handleMoplException(MoplException ex) {
        ErrorCode errorCode = ex.getErrorCode();

        logMoplException(ex, errorCode.getHttpStatus());

        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ErrorResponse.from(ex));
    }

    // 입력값 검증 예외 처리
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {

        Map<String, String> details = new LinkedHashMap<>();

        // 필드별 검증 오류 처리
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            String message = error.isBindingFailure() ? "올바르지 않은 값입니다" : getDefaultMessage(error);

            addDetail(details, error.getField(), message);
        }

        // 객체 전체에 대한 검증 오류 처리
        for (ObjectError error : exception.getBindingResult().getGlobalErrors()) {
            addDetail(details, error.getObjectName(), getDefaultMessage(error));
        }

        return badRequest(exception, details);
    }

    private String getDefaultMessage(ObjectError error) {
        String message = error.getDefaultMessage();
        return message == null ? "올바르지 않은 값입니다" : message;
    }

    private void addDetail(Map<String, String> details, String key, String message) {
        details.merge(key, message, (first, next) -> first + "; " + next);
    }

    private ResponseEntity<ErrorResponse> badRequest(Exception exception, Map<String, String> details) {
        log.warn("요청 검증 실패. exceptionType={}", exception.getClass().getSimpleName());
        ErrorCode code = ErrorCode.INVALID_INPUT_VALUE;
        return ResponseEntity.badRequest().body(new ErrorResponse(code.name(), code.getMessage(), details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        return badRequest(exception, Map.of("request", "JSON 형식과 필드 타입을 확인해 주세요"));
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class,
            MissingServletRequestPartException.class,
            BindException.class
    })
    public ResponseEntity<ErrorResponse> handleInvalidRequest() {
        ErrorCode errorCode = ErrorCode.INVALID_INPUT_VALUE;

        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ErrorResponse.from(errorCode));
    }

    // 인증 및 인가 실패는 Spring Security 필터 체인에서 처리
    @ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
    public void handleSecurityException(RuntimeException exception) {
        throw exception;
    }

    // 처리되지 않은 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception exception) {
        // Spring 프레임워크의 4xx 오류 상태 및 헤더 유지
        if (exception instanceof org.springframework.web.ErrorResponse errorResponse && errorResponse.getStatusCode().is4xxClientError()) {

            log.warn("프레임워크 요청 예외가 발생했습니다. exceptionType={}", exception.getClass().getSimpleName());

            return ResponseEntity
                    .status(errorResponse.getStatusCode())
                    .headers(errorResponse.getHeaders())
                    .body(new ErrorResponse(
                            exception.getClass().getSimpleName(),
                            ErrorCode.INVALID_INPUT_VALUE.getMessage(),
                            Map.of()
                    ));
        }

        // 예상하지 못한 서버 오류 → 500
        log.error("처리되지 않은 서버 오류가 발생했습니다.", exception);

        return ResponseEntity.status(ErrorCode.INTERNAL_SERVER_ERROR.getHttpStatus()).body(ErrorResponse.internalError());
    }

    // 공통 비즈니스 예외 로깅
    private void logMoplException(MoplException exception, HttpStatus status) {
        if (status.is5xxServerError()) {
            log.error(
                    "서버 오류가 발생했습니다. errorCode={}, message={}",
                    exception.getErrorCode(),
                    exception.getMessage(),
                    exception
            );
            return;
        }

        log.warn("비즈니스 예외가 발생했습니다. errorCode={}", exception.getErrorCode());
    }
}
