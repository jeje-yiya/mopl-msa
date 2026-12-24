package jejeyiya.mopl.realtime.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestControllerAdvice(basePackages = "jejeyiya.mopl.realtime.domain")
class ApiExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErrorResponse> invalidRequest(Exception ex) {
        return ResponseEntity.badRequest().body(new ErrorResponse(ex.getClass().getSimpleName(),
                "요청 본문 또는 필드 값이 올바르지 않습니다."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> rejected(ResponseStatusException ex) {
        if (ex.getStatusCode().is5xxServerError()) {
            log.error("서비스 요청 실패", ex);
        }
        return ResponseEntity.status(ex.getStatusCode())
                .body(new ErrorResponse(ex.getClass().getSimpleName(), ex.getReason()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unexpected(Exception ex) {
        log.error("요청 처리 실패", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("InternalServerError", "요청을 처리할 수 없습니다."));
    }
}
