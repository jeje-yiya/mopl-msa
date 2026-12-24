package jejeyiya.mopl.realtime.global.security;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

public record CurrentUser(UUID id, Jwt jwt) {

    public static CurrentUser from(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject != null) {
            try {
                UUID id = UUID.fromString(subject);
                if (id.toString().equalsIgnoreCase(subject)) {
                    return new CurrentUser(id, jwt);
                }
            } catch (IllegalArgumentException ignored) {
                // 잘못된 sub는 다른 토큰 인증 실패와 동일하게 처리한다.
            }
        }
        throw new InvalidBearerTokenException("사용자 ID를 확인할 수 없습니다.");
    }
}
