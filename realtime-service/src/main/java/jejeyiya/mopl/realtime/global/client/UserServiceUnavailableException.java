package jejeyiya.mopl.realtime.global.client;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientException;

public class UserServiceUnavailableException extends RuntimeException {

    private UserServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public static UserServiceUnavailableException from(HttpStatusCode status) {
        return new UserServiceUnavailableException("사용자 조회 요청에 HTTP %d 응답이 반환되었습니다."
                .formatted(status.value()), null);
    }

    public static UserServiceUnavailableException from(RestClientException cause) {
        return new UserServiceUnavailableException("사용자 서비스 조회 요청에 실패했습니다.", cause);
    }
}
