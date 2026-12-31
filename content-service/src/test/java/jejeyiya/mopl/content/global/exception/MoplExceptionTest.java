package jejeyiya.mopl.content.global.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class MoplExceptionTest {

    @Test
    @DisplayName("오류 코드, 상세 정보와 원인 예외를 보존한다")
    void 공통_예외_정보_보존() {
        Throwable cause = new IllegalStateException("Bad Request");
        Map<String, String> details = new HashMap<>();
        details.put("title", "생성 실패");

        MoplException exception = new TestMoplException(
                ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID,
                details,
                cause
        );
        details.put("title", "올바르지 않음");

        assertAll(
                () -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID),
                () -> assertThat(exception.getMessage()).isEqualTo(ErrorCode.PLAYLIST_ATTRIBUTE_VALUE_INVALID.getMessage()),
                () -> assertThat(exception.getDetails()).containsEntry("title", "생성 실패"),
                () -> assertThat(exception.getCause()).isSameAs(cause),
                () -> assertThatThrownBy(() -> exception.getDetails().put("other", "value")).isInstanceOf(UnsupportedOperationException.class)
        );
    }

    @Test
    @DisplayName("상세 정보가 없으면 빈 Map을 사용한다")
    void 상세_정보_기본값() {
        MoplException exception = new TestMoplException(ErrorCode.INVALID_INPUT_VALUE, null, null);
        assertThat(exception.getDetails()).isEmpty();
    }

    private static final class TestMoplException extends MoplException {
        private TestMoplException(ErrorCode errorCode, Map<String, String> details, Throwable cause) {
            super(errorCode, details, cause);
        }
    }
}
