package jejeyiya.mopl.content.global.exception;

import lombok.Getter;

import java.util.Map;

@Getter
public class MoplException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, String> details;

    public MoplException(ErrorCode errorCode) {
        this(errorCode, Map.of(), null);
    }

    protected MoplException(ErrorCode errorCode, Map<String, String> details) {
        this(errorCode, details, null);
    }

    protected MoplException(ErrorCode errorCode, Map<String, String> details, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
        this.details = getDetailsOrDefault(details);
    }

    private static Map<String, String> getDetailsOrDefault(Map<String, String> details) {
        return details == null || details.isEmpty() ? Map.of() : Map.copyOf(details);
    }
}
