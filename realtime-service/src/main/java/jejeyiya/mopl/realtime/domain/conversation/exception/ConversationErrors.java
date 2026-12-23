package jejeyiya.mopl.realtime.domain.conversation.exception;

import jejeyiya.mopl.realtime.domain.conversation.controller.ConversationController;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestControllerAdvice(assignableTypes = ConversationController.class)
class ConversationErrors {

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErrorResponse> invalidRequest(Exception ex) {
        return ResponseEntity.badRequest().body(new ErrorResponse(ex.getClass().getSimpleName(),
                "withUserId에 상대 사용자의 UUID가 필요합니다."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> rejected(ResponseStatusException ex) {
        if (ex.getStatusCode().is5xxServerError()) {
            log.error("대화 생성 중 사용자 조회 실패", ex);
        }
        return ResponseEntity.status(ex.getStatusCode())
                .body(new ErrorResponse(ex.getClass().getSimpleName(), ex.getReason()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unexpected(Exception ex) {
        log.error("대화 생성 실패", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("InternalServerError", "대화를 생성할 수 없습니다."));
    }
}
