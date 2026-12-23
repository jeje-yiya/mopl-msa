package jejeyiya.mopl.content.global.exception;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@DisplayName("전역 예외 처리")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("플레이리스트 속성 오류를 필드 정보가 포함된 400 응답으로 변환한다")
    void 도메인_예외_응답_변환() {
        // given
        MoplException exception = new MoplException(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID, Map.of("fieldName", "title", "maxLength", "150"));

        // when
        ResponseEntity<ErrorResponse> response = handler.handleMoplException(exception);

        // then
        assertAll(
                () -> assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST),
                () -> assertThat(response.getBody()).isEqualTo(new ErrorResponse(
                        "PLAYLIST_ATTRIBUTE_VALUE_INVALID",
                        ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID.getMessage(),
                        Map.of("fieldName", "title", "maxLength", "150")
                ))
        );
    }

    @Test
    @DisplayName("DB 잠금 실패 시 내부 예외 이름과 상세 정보를 숨긴다")
    void 서버_도메인_예외_정보_보호() {
        // given
        MoplException exception = new MoplException(ErrorCode.ADVISORY_LOCK_FAILED, Map.of("key", "secret"));

        // when
        ResponseEntity<ErrorResponse> response = handler.handleMoplException(exception);

        // then
        assertInternalError(response);
    }

    @Test
    @DisplayName("내부 인자 오류를 500으로 처리하고 원인 메시지를 숨긴다")
    void 예상하지_못한_서버_오류() {
        // given
        IllegalArgumentException exception = new IllegalArgumentException("secret");

        // when
        ResponseEntity<ErrorResponse> response = handler.handleUnexpectedException(exception);

        // then
        assertInternalError(response);
    }

    private void assertInternalError(ResponseEntity<ErrorResponse> response) {
        assertAll(
                () -> assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR),
                () -> assertThat(response.getBody()).isEqualTo(new ErrorResponse("Exception", ErrorCode.INTERNAL_SERVER_ERROR.getMessage(), Map.of()))
        );
    }
}
