package jejeyiya.mopl.realtime.global.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

public record CurrentUser(UUID id, Jwt jwt) implements OAuth2AuthenticatedPrincipal {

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

    @Override
    public String getName() {
        return jwt.getSubject();
    }

    @Override
    public Map<String, Object> getAttributes() {
        return jwt.getClaims();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Scope and bearer authorities are supplied by JwtAuthenticationConverter.
        return List.of();
    }
}
