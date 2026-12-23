package jejeyiya.mopl.realtime.global.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

@Schema(requiredProperties = {"exceptionName", "message"})
public record ErrorResponse(String exceptionName, String message, Map<String, String> details) {

    public ErrorResponse(String exceptionName, String message) {
        this(exceptionName, message, Map.of());
    }
}
